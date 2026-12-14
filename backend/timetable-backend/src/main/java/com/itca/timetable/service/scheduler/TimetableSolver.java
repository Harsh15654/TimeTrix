
package com.itca.timetable.service.scheduler;

import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Timetable generator using Constraint Satisfaction Problem (CSP):
 * Backtracking, MRV and Forward Checking.
 *
 * Variable = a session.
 * Value = a placement (start slot, faculty, room).
 *
 * Hard constraints:
 * Faculty/room/class(batch) no overlap, faculty eligibility and availability,
 * room type and capacity, practical blocks, weekly faculty workload,
 * resources already booked by other live timetables (external bookings),
 * exactly one faculty per individual session; different sessions may use different faculty.
 *
 * Soft preferences only control the order in which values are tried.
 */
public final class TimetableSolver {

    private final SolverInput input;

    private final int slotCount;
    private final int dayCount;
    private final int[] slotDay;
    private final int[] slotPeriod;
    private final boolean[] slotTeaching;
    private final long[] slotId;

    private final int facCount;
    private final long[] facId;
    private final int[] facMax;
    private final boolean[] facActive;
    private final List<Set<Long>> facEligible = new ArrayList<>();           // theory subjects
    private final List<Set<Long>> facPracticalEligible = new ArrayList<>();  // practical subjects
    private final boolean[][] facPreferred;
    private final Map<String, List<SolverInput.FixedSlot>> fixedByKey = new HashMap<>();
    /**
     * Key = classId|subjectId|sessionType|batchNo → forced facultyId.
     * batchNo=0 entries also apply to every specific batch of that type.
     */
    private final Map<String, Long> forcedFacultyByKey = new HashMap<>();
    private final boolean[][] facUnavail;
    /** Periods already used by other live timetables (external bookings). */
    private final boolean[][] facBusy;
    private final int[] facExtLoad;

    private final int roomCount;
    private final long[] roomId;
    private final RoomType[] roomType;
    private final int[] roomCap;
    private final boolean[] roomAvail;
    private final String[] roomPolicy;          // DEDICATED / HOME_PREFERRED / SHARED
    private final Long[] roomDedicatedClassId;  // owner class for DEDICATED
    private final boolean[] roomAllowFallback;
    private final boolean[][] roomBusy;

    private Session[] ses;
    private Placement[][] dom;
    private boolean[][] alive;
    private int[] aliveCount;
    private int[] eligibleFacCount;
    private boolean[] assigned;
    private Placement[] chosen;
    private long[] wipeouts;
    private int[] facLoad;
    private int[][] facDayLoad;
    private int[][] classDayLoad;
    private int[][] groupDayCount;

    private long[] trail = new long[4096];
    private int trailSize;
    private long nodes;
    private long deadline;
    private boolean limitHit;
    private String limitReason = "";

    public TimetableSolver(SolverInput input) {
        this.input = input;

        List<SolverInput.SlotInfo> slots = new ArrayList<>(input.slots());
        slots.sort(Comparator.comparingInt(SolverInput.SlotInfo::dayIndex)
                .thenComparingInt(SolverInput.SlotInfo::period));

        slotCount = slots.size();
        slotDay = new int[slotCount];
        slotPeriod = new int[slotCount];
        slotTeaching = new boolean[slotCount];
        slotId = new long[slotCount];

        int maxDay = 0;
        for (int i = 0; i < slotCount; i++) {
            SolverInput.SlotInfo s = slots.get(i);
            slotDay[i] = s.dayIndex();
            slotPeriod[i] = s.period();
            slotTeaching[i] = s.teaching();
            slotId[i] = s.id();
            maxDay = Math.max(maxDay, s.dayIndex());
        }
        dayCount = maxDay + 1;

        List<SolverInput.FacultyInfo> fac = input.faculty();
        facCount = fac.size();
        facId = new long[facCount];
        facMax = new int[facCount];
        facActive = new boolean[facCount];
        facUnavail = new boolean[facCount][slotCount];
        facPreferred = new boolean[facCount][slotCount];
        facBusy = new boolean[facCount][slotCount];
        facExtLoad = new int[facCount];

        for (int f = 0; f < facCount; f++) {
            SolverInput.FacultyInfo info = fac.get(f);
            facId[f] = info.id();
            facMax[f] = info.maxWeeklyPeriods();
            facActive[f] = info.active();
            facEligible.add(info.eligibleSubjectIds());
            facPracticalEligible.add(info.practicalSubjectIds());

            for (int i = 0; i < slotCount; i++) {
                facUnavail[f][i] = info.unavailableSlotIds().contains(slotId[i]);
                facPreferred[f][i] = info.preferredSlotIds().contains(slotId[i]);
            }
        }

        List<SolverInput.RoomInfo> rooms = input.rooms();
        roomCount = rooms.size();
        roomId = new long[roomCount];
        roomType = new RoomType[roomCount];
        roomCap = new int[roomCount];
        roomAvail = new boolean[roomCount];
        roomPolicy = new String[roomCount];
        roomDedicatedClassId = new Long[roomCount];
        roomAllowFallback = new boolean[roomCount];
        roomBusy = new boolean[roomCount][slotCount];

        for (int r = 0; r < roomCount; r++) {
            SolverInput.RoomInfo info = rooms.get(r);
            roomId[r] = info.id();
            roomType[r] = info.type();
            roomCap[r] = info.capacity();
            roomAvail[r] = info.available();
            roomPolicy[r] = info.allocationPolicy() == null ? "SHARED" : info.allocationPolicy();
            roomDedicatedClassId[r] = info.dedicatedClassId();
            roomAllowFallback[r] = info.allowFallback();
        }

        applyExternalBookings();

        List<SolverInput.FixedSlot> fixed = new ArrayList<>(input.fixedSlots());
        fixed.sort(java.util.Comparator.comparingLong(SolverInput.FixedSlot::slotId));

        for (SolverInput.FixedSlot fs : fixed) {
            fixedByKey.computeIfAbsent(
                    fixedKey(fs.classId(), fs.subjectId(), fs.type(), fs.batchNo()),
                    k -> new ArrayList<>()).add(fs);
        }

        for (SolverInput.TeachingAssignmentInfo ta : input.teachingAssignments()) {
            String key = fixedKey(ta.classId(), ta.subjectId(), ta.sessionType(), ta.batchNo());
            // Last write wins if duplicates exist (readiness should prevent this).
            forcedFacultyByKey.put(key, ta.facultyId());
        }
    }

    /** Marks faculty/room periods used by other live timetables. */
    private void applyExternalBookings() {
        Map<Long, Integer> slotIdx = new HashMap<>();
        Map<Long, Integer> facIdx = new HashMap<>();
        Map<Long, Integer> roomIdx = new HashMap<>();

        for (int i = 0; i < slotCount; i++) {
            slotIdx.put(slotId[i], i);
        }
        for (int f = 0; f < facCount; f++) {
            facIdx.put(facId[f], f);
        }
        for (int r = 0; r < roomCount; r++) {
            roomIdx.put(roomId[r], r);
        }

        for (SolverInput.ExternalBooking b : input.externalBookings()) {
            Integer s = slotIdx.get(b.slotId());
            Integer f = facIdx.get(b.facultyId());
            Integer r = roomIdx.get(b.roomId());

            if (s == null) {
                continue;
            }
            if (f != null) {
                facBusy[f][s] = true;
                facExtLoad[f]++;
            }
            if (r != null) {
                roomBusy[r][s] = true;
            }
        }
    }

    // Public entry point

    public SolverResult solve() {
        long startNanos = System.nanoTime();
        deadline = startNanos + input.timeLimitSeconds() * 1_000_000_000L;

        SessionExpander.Expansion expansion = SessionExpander.expand(input.classes());

        if (!expansion.invalid().isEmpty()) {
            return failure("INVALID_WORKLOAD",
                    expansion.invalid().size() + " class/subject workload(s) are invalid.",
                    expansion.invalid(), startNanos);
        }

        ses = expansion.sessions().toArray(new Session[0]);

        if (ses.length == 0) {
            return failure("NO_SESSIONS",
                    "No sessions to schedule: classes have no subjects with weekly hours.",
                    List.of(), startNanos);
        }

        SolverResult preCheckFailure = buildDomains(startNanos);
        if (preCheckFailure != null) {
            return preCheckFailure;
        }

        initState();
        boolean found = search(0);
        long ms = elapsedMs(startNanos);

        if (found) {
            return buildSuccess(ms);
        }

        String code = limitHit
                ? "SEARCH_LIMIT_REACHED"
                : "NO_TIMETABLE_UNDER_CONSTRAINTS";

        String message = limitHit
                ? "Search stopped (" + limitReason + ") after " + nodes
                + " nodes before a full timetable was found."
                : "The whole search space was explored: no timetable satisfies all hard constraints with the current data.";

        return failure(code, message, topBlockers(), startNanos);
    }

    // Step 1: Build possible placements and run pre-checks

    private SolverResult buildDomains(long startNanos) {
        int n = ses.length;
        dom = new Placement[n][];
        eligibleFacCount = new int[n];

        List<SolverResult.Blocking> blocking = new ArrayList<>();
        String firstCode = null;
        Map<String, Integer> fixedUsed = new HashMap<>();

        for (int s = 0; s < n; s++) {
            Session x = ses[s];

            // Coordinator TeachingAssignment is mandatory.
            // batchNo=0 assignment also applies to every concrete batch.
            // If no assignment exists the solver must NOT pick any faculty.
            Long forcedFacId = forcedFacultyByKey.get(
                    fixedKey(x.classId(), x.subjectId(), x.type(), x.batchNo()));
            if (forcedFacId == null && x.batchNo() != 0) {
                forcedFacId = forcedFacultyByKey.get(
                        fixedKey(x.classId(), x.subjectId(), x.type(), 0));
            }

            List<Integer> facs = new ArrayList<>();
            if (forcedFacId != null) {
                for (int f = 0; f < facCount; f++) {
                    if (facId[f] != forcedFacId) {
                        continue;
                    }
                    if (facActive[f]
                            && eligible(f, x)
                            && facMax[f] - facExtLoad[f] >= x.blockSize()) {
                        facs.add(f);
                    }
                }
            }
            // forcedFacId == null → facs stays empty → MISSING_TEACHING_ASSIGNMENT

            List<Integer> rooms = candidateRooms(x);
            List<Integer> starts = validStarts(x.blockSize());

            List<Placement> list = new ArrayList<>();

            for (int st : starts) {
                for (int f : facs) {
                    if (!facultyFree(f, st, x.blockSize())) {
                        continue;
                    }
                    for (int r : rooms) {
                        if (roomFree(r, st, x.blockSize())) {
                            list.add(new Placement(st, f, r));
                        }
                    }
                }
            }

            boolean emptyBeforeFixed = list.isEmpty();
            boolean fixedRestricted = false;
            List<SolverInput.FixedSlot> fixedList = fixedByKey.get(fixedKey(x));

            if (fixedList != null) {
                int used = fixedUsed.merge(fixedKey(x), 1, Integer::sum) - 1;

                if (used < fixedList.size()) {
                    SolverInput.FixedSlot fs = fixedList.get(used);
                    fixedRestricted = true;
                    list.removeIf(p -> facId[p.fac()] != fs.facultyId()
                            || slotId[p.start()] != fs.slotId());
                }
            }

            if (list.size() >= (1 << 20)) {
                blocking.add(new SolverResult.Blocking(x.key(),
                        "DOMAIN_TOO_LARGE: " + list.size()
                                + " possible placements; reduce rooms, faculty or slots for this run"));
                if (firstCode == null) {
                    firstCode = "DOMAIN_TOO_LARGE";
                }
            }

            if (list.isEmpty()) {
                String code;
                String why;

                if (fixedRestricted && !emptyBeforeFixed) {
                    code = "FIXED_SLOT_IMPOSSIBLE";
                    why = "the fixed faculty cannot teach this session at the fixed time "
                            + "(not eligible, inactive, unavailable, workload full, "
                            + "already booked, or not a valid start slot)";
                } else if (forcedFacId == null) {
                    code = "MISSING_TEACHING_ASSIGNMENT";
                    why = "no TeachingAssignment covers this class/subject/session/batch; "
                            + "the solver will not choose a faculty automatically";
                } else if (facs.isEmpty() && forcedFacId != null) {
                    code = "ASSIGNED_FACULTY_UNAVAILABLE";
                    why = "the coordinator-assigned faculty cannot teach this session "
                            + "(inactive, not eligible for this session type, workload full, "
                            + "or already booked in other active timetables)";
                } else if (facs.isEmpty() && hasEligibleIgnoringLoad(x)) {
                    code = "FACULTY_WORKLOAD_FULL";
                    why = "assigned faculty has no weekly periods left "
                            + "(already used by other active timetables or their own limit)";
                } else if (facs.isEmpty()) {
                    code = "NO_ELIGIBLE_FACULTY";
                    why = "assigned faculty is not eligible for "
                            + (x.type() == SessionType.PRACTICAL ? "practical" : "theory")
                            + " sessions of this subject";
                } else if (rooms.isEmpty()) {
                    code = "NO_SUITABLE_ROOM";
                    why = "no available " + x.roomType()
                            + " has capacity for " + x.requiredCapacity() + " students";
                } else if (starts.isEmpty()) {
                    code = "NO_VALID_START_SLOT";
                    why = "no teaching slot can hold a block of "
                            + x.blockSize() + " period(s)";
                } else if (existsIgnoringExternal(facs, rooms, starts, x.blockSize())) {
                    code = "RESOURCE_ALREADY_BOOKED";
                    why = "every possible faculty, room and time is already booked in "
                            + "other active timetables";
                } else {
                    code = "NO_VALID_START_SLOT";
                    why = "every eligible faculty is unavailable at every valid start slot";
                }

                if (firstCode == null) {
                    firstCode = code;
                }

                blocking.add(new SolverResult.Blocking(x.key(), code + ": " + why));
            }

            dom[s] = list.toArray(new Placement[0]);
            eligibleFacCount[s] = facs.size();
        }

        // Fixed slots that no session can use (more fixed slots than weekly sessions,
        // or the subject is not part of the class).
        for (Map.Entry<String, List<SolverInput.FixedSlot>> e : fixedByKey.entrySet()) {
            int used = fixedUsed.getOrDefault(e.getKey(), 0);

            if (used < e.getValue().size()) {
                blocking.add(new SolverResult.Blocking(
                        "FIXED " + e.getKey(),
                        "FIXED_SLOT_IMPOSSIBLE: " + e.getValue().size()
                                + " fixed slot(s) are set but only " + used
                                + " such session(s) exist per week"));
                if (firstCode == null) {
                    firstCode = "FIXED_SLOT_IMPOSSIBLE";
                }
            }
        }

        if (!blocking.isEmpty()) {
            return failure(firstCode,
                    blocking.size() + " session(s) have no possible placement before the search even starts.",
                    blocking, startNanos);
        }

        // Pre-check: subject workload versus eligible faculty capacity.

        // Key = subject + kind of session, because theory and practical
        // eligibility are separate.
        Map<String, Integer> demand = new LinkedHashMap<>();
        Map<String, Session> sample = new HashMap<>();

        for (Session x : ses) {
            String key = x.subjectId() + "|" + (x.type() == SessionType.PRACTICAL ? "P" : "T");
            demand.merge(key, x.blockSize(), Integer::sum);
            sample.putIfAbsent(key, x);
        }

        for (Map.Entry<String, Integer> entry : demand.entrySet()) {
            Session x = sample.get(entry.getKey());
            long capacity = 0;

            for (int f = 0; f < facCount; f++) {
                if (facActive[f] && eligible(f, x)) {
                    capacity += Math.max(0, facMax[f] - facExtLoad[f]);
                }
            }

            if (entry.getValue() > capacity) {
                blocking.add(new SolverResult.Blocking(
                        "SUBJECT " + x.subjectCode()
                                + (x.type() == SessionType.PRACTICAL ? " (practical)" : " (theory)"),
                        "FACULTY_OVERLOADED: needs " + entry.getValue()
                                + " periods per week but eligible faculty can teach at most "
                                + capacity));
            }
        }

        if (!blocking.isEmpty()) {
            return failure("FACULTY_OVERLOADED",
                    "Faculty capacity is lower than the weekly workload.",
                    blocking, startNanos);
        }

        // Pre-check: class/batch workload versus available teaching slots.

        int teachingSlots = 0;
        for (boolean t : slotTeaching) {
            if (t) {
                teachingSlots++;
            }
        }

        for (int classIdx = 0; classIdx < input.classes().size(); classIdx++) {
            SolverInput.ClassInfo c = input.classes().get(classIdx);
            int whole = 0;
            int[] batchLoad = new int[c.batchCount() + 1];

            for (Session x : ses) {
                if (x.classIdx() != classIdx) {
                    continue;
                }

                if (x.batchNo() == 0) {
                    whole += x.blockSize();
                } else {
                    batchLoad[x.batchNo()] += x.blockSize();
                }
            }

            for (int b = 1; b <= c.batchCount(); b++) {
                if (whole + batchLoad[b] > teachingSlots) {
                    blocking.add(new SolverResult.Blocking(
                            c.code() + " batch " + b,
                            "INSUFFICIENT_TEACHING_SLOTS: needs "
                                    + (whole + batchLoad[b])
                                    + " periods but the week has only " + teachingSlots));
                }
            }
        }

        if (!blocking.isEmpty()) {
            return failure("INSUFFICIENT_TEACHING_SLOTS",
                    "A class needs more periods than the week provides.",
                    blocking, startNanos);
        }

        return null;
    }

    /**
     * Rooms of the right type and size, respecting allocation policy.
     *
     * DEDICATED room: only its dedicated class may use it (unless allowFallback
     * on the room is true AND this is not a different dedicated claim).
     * HOME_PREFERRED / homeRoomId: preferred in ordering (soft).
     * SHARED: any class may use it.
     */
    private List<Integer> candidateRooms(Session x) {
        List<Integer> list = new ArrayList<>();

        for (int r = 0; r < roomCount; r++) {
            if (!roomAvail[r]
                    || roomType[r] != x.roomType()
                    || roomCap[r] < x.requiredCapacity()) {
                continue;
            }

            String policy = roomPolicy[r];
            Long owner = roomDedicatedClassId[r];

            if ("DEDICATED".equals(policy) && owner != null) {
                // Only the owner class may book a dedicated room.
                if (owner != x.classId()) {
                    continue;
                }
            }

            list.add(r);
        }

        // Soft ordering: home room first, then dedicated-to-this-class,
        // then smaller capacity (better fit), then index.
        list.sort(Comparator
                .comparingInt((Integer r) ->
                        x.homeRoomId() != null && roomId[r] == x.homeRoomId() ? 0 : 1)
                .thenComparingInt(r ->
                        roomDedicatedClassId[r] != null
                                && roomDedicatedClassId[r] == x.classId() ? 0 : 1)
                .thenComparingInt(r -> roomCap[r])
                .thenComparingInt(r -> r));

        return list;
    }

    /** Start slots where a block fits inside one day without crossing a break or lunch. */
    private List<Integer> validStarts(int size) {
        List<Integer> starts = new ArrayList<>();

        for (int i = 0; i < slotCount; i++) {
            if (!slotTeaching[i]) {
                continue;
            }

            boolean ok = true;

            for (int k = 1; k < size; k++) {
                int j = i + k;

                if (j >= slotCount
                        || !slotTeaching[j]
                        || slotDay[j] != slotDay[i]
                        || slotPeriod[j] != slotPeriod[i] + k) {
                    ok = false;
                    break;
                }
            }

            if (ok) {
                starts.add(i);
            }
        }

        return starts;
    }

    private boolean facultyFree(int f, int start, int size) {
        for (int k = 0; k < size; k++) {
            if (facUnavail[f][start + k] || facBusy[f][start + k]) {
                return false;
            }
        }
        return true;
    }

    private static String fixedKey(long classId, long subjectId, SessionType type, int batchNo) {
        return classId + "|" + subjectId + "|" + type + "|" + batchNo;
    }

    private static String fixedKey(Session x) {
        return fixedKey(x.classId(), x.subjectId(), x.type(), x.batchNo());
    }

    /** Theory (lecture, tutorial) and practical eligibility are kept apart. */
    private boolean eligible(int f, Session x) {
        return eligible(f, x.subjectId(), x.type() == SessionType.PRACTICAL);
    }

    private boolean eligible(int f, long subjectId, boolean practical) {
        return (practical ? facPracticalEligible : facEligible).get(f).contains(subjectId);
    }

    private boolean hasEligibleIgnoringLoad(Session x) {
        for (int f = 0; f < facCount; f++) {
            if (facActive[f] && eligible(f, x)) {
                return true;
            }
        }
        return false;
    }

    private boolean roomFree(int r, int start, int size) {
        for (int k = 0; k < size; k++) {
            if (roomBusy[r][start + k]) {
                return false;
            }
        }
        return true;
    }

    /** True if a placement would exist when other live timetables were ignored. */
    private boolean existsIgnoringExternal(List<Integer> facs, List<Integer> rooms,
                                           List<Integer> starts, int size) {
        for (int st : starts) {
            for (int f : facs) {
                boolean free = true;
                for (int k = 0; k < size; k++) {
                    if (facUnavail[f][st + k]) {
                        free = false;
                        break;
                    }
                }
                if (free && !rooms.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    // Step 2: Backtracking search with MRV and Forward Checking

    private void initState() {
        int n = ses.length;
        alive = new boolean[n][];
        aliveCount = new int[n];

        for (int s = 0; s < n; s++) {
            alive[s] = new boolean[dom[s].length];
            Arrays.fill(alive[s], true);
            aliveCount[s] = dom[s].length;
        }

        assigned = new boolean[n];
        chosen = new Placement[n];
        wipeouts = new long[n];
        facLoad = facExtLoad.clone();
        facDayLoad = new int[facCount][dayCount];
        classDayLoad = new int[input.classes().size()][dayCount];

        int groups = 0;
        for (Session x : ses) {
            groups = Math.max(groups, x.groupIdx() + 1);
        }
        groupDayCount = new int[groups][dayCount];
    }

    private boolean search(int assignedCount) {
        if (assignedCount == ses.length) {
            return true;
        }

        if (checkLimit()) {
            return false;
        }

        int s = selectVariable();
        int[] order = orderedValues(s);

        for (int vi : order) {
            if (checkLimit()) {
                return false;
            }

            nodes++;
            Placement p = dom[s][vi];

            assign(s, p);
            int mark = trailSize;

            if (forwardCheck(s, p) && search(assignedCount + 1)) {
                return true;
            }

            undoTo(mark);
            unassign(s, p);

            if (limitHit) {
                return false;
            }
        }

        return false;
    }

    /** MRV: fewest remaining choices first. */
    private int selectVariable() {
        int best = -1;

        for (int u = 0; u < ses.length; u++) {
            if (assigned[u]) {
                continue;
            }

            if (best == -1) {
                best = u;
                continue;
            }

            if (aliveCount[u] != aliveCount[best]) {
                if (aliveCount[u] < aliveCount[best]) {
                    best = u;
                }
                continue;
            }

            if (ses[u].blockSize() != ses[best].blockSize()) {
                if (ses[u].blockSize() > ses[best].blockSize()) {
                    best = u;
                }
                continue;
            }

            if (eligibleFacCount[u] < eligibleFacCount[best]) {
                best = u;
            }
        }

        return best;
    }

    /** Soft preferences: lower score = tried first. */
    private int[] orderedValues(int s) {
        Session x = ses[s];
        Placement[] d = dom[s];
        boolean[] a = alive[s];

        long[] keys = new long[aliveCount[s]];
        int k = 0;

        for (int vi = 0; vi < d.length; vi++) {
            if (a[vi]) {
                keys[k++] = ((long) score(x, d[vi]) << 20) | vi;
            }
        }

        Arrays.sort(keys);

        int[] order = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            order[i] = (int) (keys[i] & 0xFFFFF);
        }

        return order;
    }

    private int score(Session x, Placement p) {
        int day = slotDay[p.start()];
        int period = slotPeriod[p.start()];

        // Soft preferences only (lower = tried first).
        // Pattern inspired by real college TT (MMMUT-style):
        //  - Practicals prefer morning block (periods 1-4, before lunch)
        //  - Lectures/tutorials may use morning OR afternoon
        //  - Spread across days; avoid dumping everything on Mon morning
        //  - Fill both halves of a day (avoid empty afternoon while morning is packed)
        //  - Prefer home/dedicated room and faculty PREFERRED slots
        //
        // NOTE: Do NOT add raw "period" as a cost — that packed all work
        // into period 1-2 and left afternoon empty (seen in gen #5).

        int sc = groupDayCount[x.groupIdx()][day] * 120
                + classDayLoad[x.classIdx()][day] * 10
                + facDayLoad[p.fac()][day] * 6
                + facLoad[p.fac()] * 2;

        // Morning = periods 1..4, Afternoon = periods 6..9 (5 is lunch).
        boolean morning = period <= 4;
        boolean afternoon = period >= 6;

        if (x.type() == SessionType.PRACTICAL) {
            // Labs almost always sit in morning consecutive blocks in real TT.
            if (afternoon) {
                sc += 40;
            }
            // Slightly prefer starting at period 1 or 3 (classic 2-period lab slots).
            if (period == 1 || period == 3) {
                sc -= 8;
            } else if (period == 2 || period == 4) {
                sc -= 3;
            }
        } else {
            // Theory / tutorial: encourage some afternoon use so the day is balanced.
            // If this class already has morning load today, prefer afternoon next.
            int dayLoad = classDayLoad[x.classIdx()][day];
            if (dayLoad >= 2 && afternoon) {
                sc -= 12;
            }
            if (dayLoad == 0 && morning) {
                // First session of the day: morning is fine.
                sc -= 2;
            }
            // Mild preference for mid-morning / early afternoon over last period.
            if (period == 9) {
                sc += 6;
            }
        }

        // If class already has activity this day, keep them engaged (reduce long gaps).
        if (classDayLoad[x.classIdx()][day] > 0) {
            sc -= 6;
        }

        // Home room / dedicated room soft preference.
        if (x.homeRoomId() != null && roomId[p.room()] != x.homeRoomId()) {
            sc += 15;
        }
        if (roomDedicatedClassId[p.room()] != null
                && roomDedicatedClassId[p.room()] == x.classId()) {
            sc -= 10;
        }

        // Prefer tighter capacity fit.
        sc += (roomCap[p.room()] - x.requiredCapacity()) / 5;

        // Faculty preferred slots are strong soft signal.
        if (facPreferred[p.fac()][p.start()]) {
            sc -= 60;
        }

        return sc;
    }

    private void assign(int s, Placement p) {
        Session x = ses[s];
        int day = slotDay[p.start()];

        assigned[s] = true;
        chosen[s] = p;

        facLoad[p.fac()] += x.blockSize();
        facDayLoad[p.fac()][day] += x.blockSize();
        classDayLoad[x.classIdx()][day] += x.blockSize();
        groupDayCount[x.groupIdx()][day] += x.blockSize();
    }

    private void unassign(int s, Placement p) {
        Session x = ses[s];
        int day = slotDay[p.start()];

        assigned[s] = false;
        chosen[s] = null;

        facLoad[p.fac()] -= x.blockSize();
        facDayLoad[p.fac()][day] -= x.blockSize();
        classDayLoad[x.classIdx()][day] -= x.blockSize();
        groupDayCount[x.groupIdx()][day] -= x.blockSize();
    }

    /** Remove choices that clash with the newly assigned placement. */
    private boolean forwardCheck(int s, Placement p) {
        Session x = ses[s];

        for (int u = 0; u < ses.length; u++) {
            if (assigned[u]) {
                continue;
            }

            Session y = ses[u];
            Placement[] du = dom[u];
            boolean[] au = alive[u];

            for (int vi = 0; vi < du.length; vi++) {
                if (!au[vi]) {
                    continue;
                }

                Placement q = du[vi];

                boolean overload = q.fac() == p.fac()
                        && facLoad[q.fac()] + y.blockSize() > facMax[q.fac()];


                if (overload || conflicts(x, p, y, q)) {
                    au[vi] = false;
                    aliveCount[u]--;
                    pushTrail(u, vi);
                }
            }

            if (aliveCount[u] == 0) {
                wipeouts[u]++;
                return false;
            }
        }

        return true;
    }

    /** Two placements clash if periods overlap and they share faculty, room or students. */
    private boolean conflicts(Session a, Placement pa, Session b, Placement pb) {
        int aEnd = pa.start() + a.blockSize();
        int bEnd = pb.start() + b.blockSize();

        if (pa.start() >= bEnd || pb.start() >= aEnd) {
            return false;
        }

        if (pa.fac() == pb.fac() || pa.room() == pb.room()) {
            return true;
        }

        if (a.classIdx() == b.classIdx()) {
            return a.batchNo() == 0 || b.batchNo() == 0 || a.batchNo() == b.batchNo();
        }

        return false;
    }

    private void pushTrail(int u, int vi) {
        if (trailSize == trail.length) {
            trail = Arrays.copyOf(trail, trail.length * 2);
        }

        trail[trailSize++] = ((long) u << 20) | vi;
    }

    private void undoTo(int mark) {
        while (trailSize > mark) {
            long t = trail[--trailSize];
            int u = (int) (t >> 20);
            int vi = (int) (t & 0xFFFFF);

            alive[u][vi] = true;
            aliveCount[u]++;
        }
    }

    private boolean checkLimit() {
        if (limitHit) {
            return true;
        }

        if (nodes >= input.nodeLimit()) {
            limitHit = true;
            limitReason = "node limit " + input.nodeLimit();
            return true;
        }

        if (System.nanoTime() > deadline) {
            limitHit = true;
            limitReason = "time limit " + input.timeLimitSeconds() + " s";
            return true;
        }

        return false;
    }

    // Results

    private SolverResult buildSuccess(long ms) {
        List<SolverResult.Assignment> assignments = new ArrayList<>();
        int periods = 0;

        for (int s = 0; s < ses.length; s++) {
            Placement p = chosen[s];
            Session x = ses[s];

            List<Long> slotIds = new ArrayList<>();
            for (int k = 0; k < x.blockSize(); k++) {
                slotIds.add(slotId[p.start() + k]);
            }

            assignments.add(new SolverResult.Assignment(
                    x, facId[p.fac()], roomId[p.room()], slotIds));

            periods += x.blockSize();
        }

        return new SolverResult(true, null, "Timetable generated", List.of(),
                assignments, ses.length, ses.length, periods, nodes, ms);
    }

    /** Sessions whose choices were wiped out most often. */
    private List<SolverResult.Blocking> topBlockers() {
        Integer[] ids = new Integer[ses.length];

        for (int i = 0; i < ids.length; i++) {
            ids[i] = i;
        }

        Arrays.sort(ids, (a, b) -> Long.compare(wipeouts[b], wipeouts[a]));

        List<SolverResult.Blocking> list = new ArrayList<>();

        for (int i = 0; i < ids.length && i < 5; i++) {
            if (wipeouts[ids[i]] == 0) {
                break;
            }

            list.add(new SolverResult.Blocking(
                    ses[ids[i]].key(),
                    "All its options were eliminated "
                            + wipeouts[ids[i]] + " times during the search"));
        }

        return list;
    }

    private SolverResult failure(String code, String message,
                                 List<SolverResult.Blocking> blocking,
                                 long startNanos) {

        List<SolverResult.Blocking> capped =
                blocking.size() > 20
                        ? new ArrayList<>(blocking.subList(0, 20))
                        : blocking;

        return new SolverResult(false, code, message, capped, List.of(),
                ses == null ? 0 : ses.length, 0, 0, nodes,
                elapsedMs(startNanos));
    }

    private long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
