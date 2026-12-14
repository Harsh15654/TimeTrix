
package com.itca.timetable.seed;

import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.ClassSubject;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Department;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultyAvailability;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.Program;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TimeSlot;

import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.enums.SubjectType;

import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.DepartmentRepository;
import com.itca.timetable.repository.FacultyAvailabilityRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.ProgramRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
        name = "itca.seed.demo-data",
        havingValue = "true",
        matchIfMissing = true
)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DemoDataSeeder.class);

    private record SubjectSeed(
            String code,
            String name,
            int lecture,
            int tutorial,
            int practical
    ) {}

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final ClassroomRepository classroomRepository;
    private final AcademicClassRepository classRepository;
    private final SubjectRepository subjectRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final FacultyAvailabilityRepository availabilityRepository;

    public DemoDataSeeder(
            DepartmentRepository departmentRepository,
            ProgramRepository programRepository,
            ClassroomRepository classroomRepository,
            AcademicClassRepository classRepository,
            SubjectRepository subjectRepository,
            ClassSubjectRepository classSubjectRepository,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjectRepository,
            TimeSlotRepository timeSlotRepository,
            FacultyAvailabilityRepository availabilityRepository) {

        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.classroomRepository = classroomRepository;
        this.classRepository = classRepository;
        this.subjectRepository = subjectRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (departmentRepository.count() > 0) {
            log.info("Demo data seeding skipped: database already has data.");
            return;
        }

        log.info("Seeding synthetic demo data...");

        Department dept = new Department();
        dept.setName("Demo Computer Applications");
        dept.setCode("DC-DEMO");
        dept = departmentRepository.save(dept);

        Map<String, Classroom> rooms = seedRooms();
        Map<String, TimeSlot> slots = seedTimeSlots();
        Map<String, Subject> subjects = seedSubjects(dept);
        Map<String, Faculty> faculty = seedFaculty(dept);

        seedFacultySubjects(faculty, subjects);
        seedClasses(dept, rooms, subjects);
        seedAvailability(faculty, slots);

        log.info(
                "Demo data seeded: {} rooms, {} slots, {} subjects, {} faculty.",
                rooms.size(),
                slots.size(),
                subjects.size(),
                faculty.size()
        );
    }

    // ---------- Rooms ----------

    private Map<String, Classroom> seedRooms() {

        Map<String, Classroom> rooms = new LinkedHashMap<>();

        for (int i = 101; i <= 110; i++) {
            rooms.put(
                    "R" + i,
                    saveRoom(
                            "R" + i,
                            "Classroom " + i,
                            RoomType.CLASSROOM,
                            70
                    )
            );
        }

        for (int i = 1; i <= 5; i++) {
            String code = String.format("LAB%02d", i);

            rooms.put(
                    code,
                    saveRoom(
                            code,
                            "Computer Lab " + i,
                            RoomType.LAB,
                            30
                    )
            );
        }

        return rooms;
    }

    private Classroom saveRoom(
            String code,
            String name,
            RoomType type,
            int capacity) {

        Classroom room = new Classroom();
        room.setRoomCode(code);
        room.setName(name);
        room.setRoomType(type);
        room.setCapacity(capacity);
        room.setAvailable(true);

        return classroomRepository.save(room);
    }

    // ---------- Time Slots ----------

    private Map<String, TimeSlot> seedTimeSlots() {

        /*
         * Sample Excel timing:
         *
         * Period I    : 09:10 - 10:00
         * Period II   : 10:00 - 10:50
         * Period III  : 10:50 - 11:40
         * Period IV   : 11:40 - 12:30
         *
         * Lunch       : 12:30 - 14:00
         *
         * Period V    : 14:00 - 14:45
         * Period VI   : 14:45 - 15:30
         * Period VII  : 15:30 - 16:15
         * Period VIII : 16:15 - 17:00
         *
         * Monday-Friday: All eight teaching periods.
         * Saturday: Only four morning teaching periods.
         * Sunday: Holiday.
         */

        String[][] periods = {

                // Morning
                {"1", "09:10", "10:00", "TEACHING"},
                {"2", "10:00", "10:50", "TEACHING"},
                {"3", "10:50", "11:40", "TEACHING"},
                {"4", "11:40", "12:30", "TEACHING"},

                // Lunch
                {"5", "12:30", "14:00", "LUNCH"},

                // Afternoon
                {"6", "14:00", "14:45", "TEACHING"},
                {"7", "14:45", "15:30", "TEACHING"},
                {"8", "15:30", "16:15", "TEACHING"},
                {"9", "16:15", "17:00", "TEACHING"}
        };

        DayOfWeek[] days = {
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY
        };

        Map<String, TimeSlot> slots = new HashMap<>();

        for (DayOfWeek day : days) {

            for (String[] p : periods) {

                int periodNumber = Integer.parseInt(p[0]);

                // Saturday: no classes after lunch.
                // Keep lunch as a non-teaching slot.
                if (day == DayOfWeek.SATURDAY && periodNumber > 5) {
                    continue;
                }

                TimeSlot slot = new TimeSlot();

                slot.setDayOfWeek(day);
                slot.setPeriodNumber(periodNumber);
                slot.setStartTime(LocalTime.parse(p[1]));
                slot.setEndTime(LocalTime.parse(p[2]));
                slot.setSlotType(SlotType.valueOf(p[3]));

                slots.put(
                        slotKey(day, periodNumber),
                        timeSlotRepository.save(slot)
                );
            }
        }

        log.info(
                "Time slots created: Monday-Saturday. Saturday has morning classes only."
        );

        return slots;
    }

    private String slotKey(DayOfWeek day, int period) {
        return day.name() + "-" + period;
    }

    // ---------- Subjects ----------

    private Map<String, Subject> seedSubjects(Department dept) {

        SubjectSeed[] seeds = {
                new SubjectSeed("SUB101", "Programming Fundamentals", 3, 1, 2),
                new SubjectSeed("SUB102", "Data Structures", 3, 1, 2),
                new SubjectSeed("SUB103", "Database Systems", 3, 1, 2),
                new SubjectSeed("SUB104", "Operating Systems", 3, 1, 0),
                new SubjectSeed("SUB105", "Computer Networks", 3, 1, 0),
                new SubjectSeed("SUB106", "Discrete Mathematics", 3, 1, 0),
                new SubjectSeed("SUB107", "Probability and Statistics", 2, 1, 0),
                new SubjectSeed("SUB108", "Web Technologies", 2, 0, 2),
                new SubjectSeed("SUB109", "Digital Electronics", 2, 1, 2),
                new SubjectSeed("SUB110", "Communication Skills", 2, 1, 0),
                new SubjectSeed("SUB111", "Software Engineering", 3, 1, 0),
                new SubjectSeed("SUB112", "Environmental Studies", 2, 0, 0)
        };

        Map<String, Subject> subjects = new LinkedHashMap<>();

        for (SubjectSeed s : seeds) {

            Subject subject = new Subject();
            subject.setDepartment(dept);
            subject.setCode(s.code());
            subject.setName(s.name());
            subject.setLectureHours(s.lecture());
            subject.setTutorialHours(s.tutorial());
            subject.setPracticalHours(s.practical());

            subject.setSubjectType(
                    s.practical() > 0
                            ? SubjectType.THEORY_PRACTICAL
                            : SubjectType.THEORY
            );

            subject.setRequiresLab(s.practical() > 0);
            subject.setSchedulable(true);

            subjects.put(
                    s.code(),
                    subjectRepository.save(subject)
            );
        }

        return subjects;
    }

    // ---------- Faculty ----------

    private Map<String, Faculty> seedFaculty(Department dept) {

        Map<String, Faculty> faculty = new LinkedHashMap<>();

        for (int i = 1; i <= 10; i++) {

            String code = String.format("FAC%02d", i);

            Faculty f = new Faculty();
            f.setDepartment(dept);
            f.setEmployeeCode(code);
            f.setFullName(String.format("Faculty %02d", i));
            f.setEmail(code.toLowerCase() + "@demo.example");
            f.setDesignation("Assistant Professor");
            f.setMaxWeeklyPeriods(i == 9 ? 20 : 18);
            f.setActive(true);

            faculty.put(code, facultyRepository.save(f));
        }

        return faculty;
    }

    // ---------- Faculty Subject Eligibility ----------

    private void seedFacultySubjects(
            Map<String, Faculty> faculty,
            Map<String, Subject> subjects) {

        String[][] eligibility = {
                {"FAC01", "SUB101", "SUB106"},
                {"FAC02", "SUB101", "SUB102"},
                {"FAC03", "SUB101", "SUB102"},
                {"FAC04", "SUB103", "SUB108"},
                {"FAC05", "SUB103", "SUB105", "SUB111"},
                {"FAC06", "SUB104", "SUB105", "SUB111"},
                {"FAC07", "SUB104", "SUB107", "SUB110"},
                {"FAC08", "SUB106", "SUB107"},
                {"FAC09", "SUB109", "SUB110", "SUB112"},
                {"FAC10", "SUB108", "SUB109", "SUB112"}
        };

        for (String[] row : eligibility) {

            for (int i = 1; i < row.length; i++) {

                FacultySubject link = new FacultySubject();
                link.setFaculty(faculty.get(row[0]));
                link.setSubject(subjects.get(row[i]));

                facultySubjectRepository.save(link);
            }
        }
    }

    // ---------- Programs, Classes and Subjects ----------

    private void seedClasses(
            Department dept,
            Map<String, Classroom> rooms,
            Map<String, Subject> subjects) {

        Map<String, Program> programs = new LinkedHashMap<>();

        String[][] programSeeds = {
                {"PA", "Demo Program A"},
                {"PB", "Demo Program B"},
                {"PC", "Demo Program C"}
        };

        for (String[] p : programSeeds) {

            Program program = new Program();
            program.setDepartment(dept);
            program.setCode(p[0]);
            program.setName(p[1]);
            program.setDurationSemesters(4);

            programs.put(p[0], programRepository.save(program));
        }

        String[][] classSeeds = {
                {"PA", "3", "R101", "SUB101,SUB102,SUB104,SUB106,SUB107"},
                {"PA", "5", "R102", "SUB103,SUB105,SUB108,SUB110,SUB111"},
                {"PB", "3", "R103", "SUB101,SUB106,SUB107,SUB109,SUB112"},
                {"PC", "1", "R104", "SUB106,SUB107,SUB109,SUB110,SUB112"}
        };

        for (String[] c : classSeeds) {

            AcademicClass cls = new AcademicClass();
            cls.setProgram(programs.get(c[0]));
            cls.setSemester(Integer.parseInt(c[1]));
            cls.setSection("");
            cls.setStudentStrength(60);
            cls.setBatchCount(3);
            cls.setHomeClassroom(rooms.get(c[2]));

            cls = classRepository.save(cls);

            for (String subjectCode : c[3].split(",")) {

                ClassSubject link = new ClassSubject();
                link.setAcademicClass(cls);
                link.setSubject(subjects.get(subjectCode));

                classSubjectRepository.save(link);
            }
        }
    }

    // ---------- Faculty Availability ----------

    private void seedAvailability(
            Map<String, Faculty> faculty,
            Map<String, TimeSlot> slots) {

        markUnavailable(
                faculty.get("FAC07"),
                slots.get(slotKey(DayOfWeek.FRIDAY, 1))
        );

        markUnavailable(
                faculty.get("FAC07"),
                slots.get(slotKey(DayOfWeek.FRIDAY, 2))
        );

        markUnavailable(
                faculty.get("FAC10"),
                slots.get(slotKey(DayOfWeek.MONDAY, 9))
        );
    }

    private void markUnavailable(
            Faculty faculty,
            TimeSlot slot) {

        FacultyAvailability row = new FacultyAvailability();
        row.setFaculty(faculty);
        row.setTimeSlot(slot);
        row.setReason("Synthetic demo constraint");

        availabilityRepository.save(row);
    }
}
