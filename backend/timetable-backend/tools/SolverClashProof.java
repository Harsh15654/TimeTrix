import com.itca.timetable.enums.*;
import com.itca.timetable.service.scheduler.*;
import java.util.*;

/**
 * Smart ITCA - clash-proof harness for the scheduling engine.
 * It builds a synthetic college (8 classes, shared faculty, shared rooms and labs),
 * runs the solver in WHOLE-COLLEGE and INDIVIDUAL modes, and then checks every hard
 * constraint with a SEPARATE verifier (it does not trust the solver).
 */
public class SolverClashProof {

    static int ok = 0, bad = 0;
    static void check(String name, boolean cond) {
        System.out.println((cond ? "PASS  " : "FAIL  ") + name);
        if (cond) ok++; else bad++;
    }

    // ---------------- synthetic college ----------------
    static final int DAYS = 5, PERIODS = 9;          // periods 3 and 6 are break / lunch
    static List<SolverInput.SlotInfo> slots = new ArrayList<>();
    static Map<Long, SolverInput.SlotInfo> slotById = new HashMap<>();
    static List<SolverInput.SubjectInfo> subjects = new ArrayList<>();
    static List<SolverInput.ClassInfo> classes = new ArrayList<>();
    static List<SolverInput.FacultyInfo> faculty = new ArrayList<>();
    static List<SolverInput.RoomInfo> rooms = new ArrayList<>();

    static void build(int facultyCount) {
        slots.clear(); slotById.clear(); subjects.clear(); classes.clear(); faculty.clear(); rooms.clear();
        long id = 1;
        for (int d = 0; d < DAYS; d++)
            for (int p = 1; p <= PERIODS; p++) {
                var s = new SolverInput.SlotInfo(id++, d, p, p != 3 && p != 6);
                slots.add(s); slotById.put(s.id(), s);
            }

        // 10 theory-ish subjects (lecture 3, some tutorial 1) and 4 lab subjects (practical 4)
        for (int i = 1; i <= 10; i++)
            subjects.add(new SolverInput.SubjectInfo(i, "T" + i, 3, i % 2 == 0 ? 1 : 0, 0, false));
        for (int i = 11; i <= 14; i++)
            subjects.add(new SolverInput.SubjectInfo(i, "L" + i, 0, 0, 4, true));

        for (int i = 1; i <= 8; i++)
            rooms.add(new SolverInput.RoomInfo(i, "CR" + i, RoomType.CLASSROOM, 70, true));
        for (int i = 9; i <= 12; i++)
            rooms.add(new SolverInput.RoomInfo(i, "LAB" + i, RoomType.LAB, 30, true));

        // class c teaches 4 theory subjects and 1 lab subject; subjects are SHARED between classes
        for (int c = 1; c <= 8; c++) {
            List<SolverInput.SubjectInfo> list = new ArrayList<>();
            for (int k = 0; k < 4; k++) list.add(subjects.get((c * 2 + k) % 10));
            list.add(subjects.get(10 + (c % 4)));
            classes.add(new SolverInput.ClassInfo(c, "C" + c, 60, 3, (long) c, list));
        }

        Random rnd = new Random(42);
        for (int f = 1; f <= facultyCount; f++) {
            Set<Long> theory = new HashSet<>(), practical = new HashSet<>();
            for (int s = 1; s <= 14; s++) {
                if ((s + f) % 3 == 0 || (s * f) % 5 == 0) {
                    if (s <= 10) theory.add((long) s); else practical.add((long) s);
                }
            }
            if (f % 4 == 0) for (int s = 11; s <= 14; s++) practical.add((long) s); // lab specialists
            Set<Long> unavailable = new HashSet<>();
            for (int k = 0; k < 6; k++) unavailable.add((long) (1 + rnd.nextInt(DAYS * PERIODS)));
            faculty.add(new SolverInput.FacultyInfo(f, "F" + f, 16, true, theory, unavailable, practical, Set.of()));
        }
    }

    // ---------------- independent verifier ----------------
    /** Returns a list of violations; empty = the whole timetable set is clash free. */
    static List<String> verify(List<SolverResult.Assignment> all, boolean checkWorkload) {
        List<String> v = new ArrayList<>();
        Map<Long, SolverInput.FacultyInfo> fac = new HashMap<>();
        faculty.forEach(f -> fac.put(f.id(), f));
        Map<Long, SolverInput.RoomInfo> room = new HashMap<>();
        rooms.forEach(r -> room.put(r.id(), r));

        Map<String, Integer> facSlot = new HashMap<>(), roomSlot = new HashMap<>();
        Map<String, List<Integer>> classSlot = new HashMap<>();
        Map<Long, Integer> load = new HashMap<>();
        Map<String, Integer> hours = new HashMap<>();

        for (var a : all) {
            var s = a.session();
            var f = fac.get(a.facultyId());
            var r = room.get(a.roomId());
            boolean practical = s.type() == SessionType.PRACTICAL;

            // eligibility (theory vs practical)
            Set<Long> elig = practical ? f.practicalSubjectIds() : f.eligibleSubjectIds();
            if (!elig.contains(s.subjectId())) v.add("NOT_ELIGIBLE " + f.code() + " " + s.key());
            // room type
            if ((r.type() == RoomType.LAB) != practical) v.add("WRONG_ROOM_TYPE " + r.code() + " " + s.key());
            if (r.capacity() < s.requiredCapacity()) v.add("ROOM_TOO_SMALL " + r.code() + " " + s.key());

            // practical block = consecutive teaching periods on the same day
            List<Long> ids = a.slotIds();
            if (ids.size() != s.blockSize()) v.add("BAD_BLOCK_SIZE " + s.key());
            for (int i = 0; i < ids.size(); i++) {
                var sl = slotById.get(ids.get(i));
                if (!sl.teaching()) v.add("BREAK_USED " + s.key());
                if (f.unavailableSlotIds().contains(ids.get(i))) v.add("FACULTY_UNAVAILABLE " + f.code());
                if (i > 0) {
                    var prev = slotById.get(ids.get(i - 1));
                    if (prev.dayIndex() != sl.dayIndex() || prev.period() + 1 != sl.period())
                        v.add("BLOCK_NOT_CONSECUTIVE " + s.key());
                }
                facSlot.merge(a.facultyId() + "@" + ids.get(i), 1, Integer::sum);
                roomSlot.merge(a.roomId() + "@" + ids.get(i), 1, Integer::sum);
                classSlot.computeIfAbsent(s.classId() + "@" + ids.get(i), k -> new ArrayList<>()).add(s.batchNo());
                load.merge(a.facultyId(), 1, Integer::sum);
            }
            hours.merge(s.classId() + "|" + s.subjectId() + "|" + s.type() + "|" + s.batchNo(), ids.size(), Integer::sum);
        }
        facSlot.forEach((k, n) -> { if (n > 1) v.add("FACULTY_CLASH " + k); });
        roomSlot.forEach((k, n) -> { if (n > 1) v.add("ROOM_CLASH " + k); });
        classSlot.forEach((k, batches) -> {
            // a whole-class session (batch 0) clashes with anything; same batch twice clashes
            if (batches.size() > 1 && (batches.contains(0) || new HashSet<>(batches).size() < batches.size()))
                v.add("CLASS_BATCH_CLASH " + k + " " + batches);
        });
        load.forEach((fid, n) -> { if (n > fac.get(fid).maxWeeklyPeriods()) v.add("FACULTY_OVERLOADED F" + fid + " " + n); });

        if (checkWorkload) {
            for (var c : classes) {
                for (var s : c.subjects()) {
                    int lec = hours.getOrDefault(c.id() + "|" + s.id() + "|LECTURE|0", 0);
                    if (lec != s.lectureHours()) v.add("LECTURE_HOURS " + c.code() + " " + s.code() + " " + lec);
                    for (int b = 1; b <= c.batchCount(); b++) {
                        int tut = hours.getOrDefault(c.id() + "|" + s.id() + "|TUTORIAL|" + b, 0);
                        if (tut != s.tutorialHours()) v.add("TUTORIAL_HOURS " + c.code() + " " + s.code() + " B" + b);
                        int pr = hours.getOrDefault(c.id() + "|" + s.id() + "|PRACTICAL|" + b, 0);
                        if (pr != s.practicalHours()) v.add("PRACTICAL_HOURS " + c.code() + " " + s.code() + " B" + b);
                    }
                }
            }
        }
        return v;
    }

    static SolverInput input(List<SolverInput.ClassInfo> cls, List<SolverInput.ExternalBooking> ext) {
        return new SolverInput(slots, cls, faculty, rooms, 90, 20_000_000L, ext, List.of());
    }

    static List<SolverInput.ExternalBooking> bookings(Collection<SolverResult.Assignment> as) {
        List<SolverInput.ExternalBooking> out = new ArrayList<>();
        for (var a : as) for (long s : a.slotIds()) out.add(new SolverInput.ExternalBooking(a.facultyId(), a.roomId(), s));
        return out;
    }

    public static void main(String[] args) {
        build(26);

        // ---- A. WHOLE COLLEGE: 8 classes solved together
        long t0 = System.currentTimeMillis();
        var whole = new TimetableSolver(input(classes, List.of())).solve();
        System.out.println("A. whole college: success=" + whole.success() + " sessions=" + whole.totalSessions()
                + " nodes=" + whole.nodes() + " time=" + (System.currentTimeMillis() - t0) + " ms");
        check("A1 whole-college generation succeeds", whole.success());
        if (whole.success()) {
            var v = verify(whole.assignments(), true);
            v.stream().limit(5).forEach(x -> System.out.println("      " + x));
            check("A2 independent verifier: zero faculty/room/class/batch/lab/break/eligibility/workload violations", v.isEmpty());
            Set<Long> cl = new HashSet<>();
            whole.assignments().forEach(a -> cl.add(a.session().classId()));
            check("A3 every class has its own timetable (8 classes)", cl.size() == 8);
        }

        // ---- B. INDIVIDUAL one by one, each respecting all earlier ones
        Map<Long, List<SolverResult.Assignment>> live = new LinkedHashMap<>();
        boolean allOk = true;
        long tb = System.currentTimeMillis();
        for (var c : classes) {
            List<SolverResult.Assignment> others = new ArrayList<>();
            live.values().forEach(others::addAll);
            var r = new TimetableSolver(input(List.of(c), bookings(others))).solve();
            if (!r.success()) { allOk = false; System.out.println("      class " + c.code() + " failed: " + r.reasonCode() + " " + r.message()); break; }
            live.put(c.id(), r.assignments());
        }
        System.out.println("B. individual one by one: " + live.size() + " classes in " + (System.currentTimeMillis() - tb) + " ms");
        check("B1 all 8 classes generated one by one", allOk && live.size() == 8);
        List<SolverResult.Assignment> union = new ArrayList<>();
        live.values().forEach(union::addAll);
        var vb = verify(union, true);
        vb.stream().limit(5).forEach(x -> System.out.println("      " + x));
        check("B2 union of all individual timetables is clash free (global conflict detection)", vb.isEmpty());

        // ---- C. REGENERATE one class; the other 7 stay exactly as they were
        if (live.size() == 8) {
            Map<Long, String> before = new HashMap<>();
            live.forEach((id, list) -> before.put(id, signature(list)));
            List<SolverResult.Assignment> others = new ArrayList<>();
            live.forEach((id, list) -> { if (id != 3L) others.addAll(list); });
            var r3 = new TimetableSolver(input(List.of(classes.get(2)), bookings(others))).solve();
            check("C1 regenerating class C3 succeeds", r3.success());
            if (r3.success()) {
                live.put(3L, r3.assignments());
                boolean untouched = true;
                for (var e : before.entrySet())
                    if (e.getKey() != 3L && !e.getValue().equals(signature(live.get(e.getKey())))) untouched = false;
                check("C2 the other 7 class timetables are unchanged", untouched);
                List<SolverResult.Assignment> u2 = new ArrayList<>();
                live.values().forEach(u2::addAll);
                check("C3 all 8 timetables are still clash free after the regeneration", verify(u2, true).isEmpty());
            }
        }

        // ---- D. NEGATIVE: a deliberately clashing set must be caught by the verifier
        if (whole.success()) {
            List<SolverResult.Assignment> broken = new ArrayList<>(whole.assignments());
            var first = broken.get(0);
            var other = broken.stream().filter(a -> a.session().classId() != first.session().classId()
                    && a.session().type() == first.session().type()).findFirst().get();
            broken.set(broken.indexOf(other), new SolverResult.Assignment(other.session(), first.facultyId(), other.roomId(), first.slotIds()));
            var vd = verify(broken, false);
            check("D1 verifier DETECTS an injected faculty double-booking", vd.stream().anyMatch(x -> x.startsWith("FACULTY_CLASH")));
        }

        // ---- F. TIGHT resources: fewer faculty means real backtracking is needed
        for (int n : new int[]{18, 16}) {
            build(n);
            long tf = System.currentTimeMillis();
            var tight = new TimetableSolver(input(classes, List.of())).solve();
            System.out.println("F. tight (" + n + " faculty): success=" + tight.success() + " nodes=" + tight.nodes()
                    + " time=" + (System.currentTimeMillis() - tf) + " ms"
                    + (tight.success() ? "" : "  reason=" + tight.reasonCode()));
            if (tight.success()) {
                check("F" + n + " tight run: independent verifier finds zero violations", verify(tight.assignments(), true).isEmpty());
            } else {
                check("F" + n + " tight run failed honestly (no assignments returned)", tight.assignments().isEmpty());
            }
        }

        // ---- E. IMPOSSIBLE: too few faculty -> must FAIL, never report success
        build(4);
        var tooFew = new TimetableSolver(input(classes, List.of())).solve();
        check("E1 impossible problem is reported as FAILED with a reason", !tooFew.success() && tooFew.reasonCode() != null);
        System.out.println("      reason: " + tooFew.reasonCode() + " - " + tooFew.message());
        check("E2 a failure returns NO assignments (nothing could be saved)", !tooFew.success() && tooFew.assignments().isEmpty());

        System.out.println("\nPassed " + ok + ", failed " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }

    static String signature(List<SolverResult.Assignment> list) {
        List<String> s = new ArrayList<>();
        for (var a : list) s.add(a.session().key() + ":" + a.facultyId() + ":" + a.roomId() + ":" + a.slotIds());
        Collections.sort(s);
        return String.join(";", s);
    }
}
