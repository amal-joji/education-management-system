package org.visions.ems.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.visions.ems.entity.*;
import org.visions.ems.repository.*;
import org.visions.ems.util.CodeGenerator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedDataRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);

    private final UserRepository userRepository;
    private final EducationCentreRepository centreRepository;
    private final LearningClassRepository classRepository;
    private final VolunteerRepository volunteerRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final AssessmentRepository assessmentRepository;
    private final StudentProgressRepository progressRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodeGenerator codeGenerator;
    private final MongoTemplate mongoTemplate;

    public SeedDataRunner(
            UserRepository userRepository,
            EducationCentreRepository centreRepository,
            LearningClassRepository classRepository,
            VolunteerRepository volunteerRepository,
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            AssessmentRepository assessmentRepository,
            StudentProgressRepository progressRepository,
            NotificationRepository notificationRepository,
            ActivityLogRepository activityLogRepository,
            PasswordEncoder passwordEncoder,
            CodeGenerator codeGenerator,
            MongoTemplate mongoTemplate
    ) {
        this.userRepository = userRepository;
        this.centreRepository = centreRepository;
        this.classRepository = classRepository;
        this.volunteerRepository = volunteerRepository;
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.assessmentRepository = assessmentRepository;
        this.progressRepository = progressRepository;
        this.notificationRepository = notificationRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.codeGenerator = codeGenerator;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("Seeding fictional sample dataset for Visions EMS local development...");

        User admin = createUser("admin@visions-ems.org", "Admin@2026", "Priya Sundaram", "+91 98400 11220", Role.ADMIN);

        List<EducationCentre> centres = seedCentres();
        List<LearningClass> classes = seedClasses(centres);
        List<Volunteer> volunteers = seedVolunteers(centres, classes);
        List<Student> students = seedStudents(centres, classes);
        seedAttendance(students, volunteers.get(0).getUserId());
        seedAssessmentsAndProgress(centres, classes, students, volunteers.get(0).getUserId());
        seedNotificationsAndLogs(admin, volunteers, students);

        log.info("Seed completed: {} centres, {} classes, {} volunteers, {} students",
                centres.size(), classes.size(), volunteers.size(), students.size());
    }

    private User createUser(String email, String rawPassword, String fullName, String phone, Role role) {
        User u = new User();
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setRole(role);
        u.setActive(true);
        u.setPreferredLanguage("en");
        return userRepository.save(u);
    }

    private List<EducationCentre> seedCentres() {
        List<EducationCentre> list = List.of(
                centre("VGE-TN-01", "Tiruvannamalai Learning Hub", "Tiruvannamalai", "Kilpennathur",
                        "14 Bharathiyar Street, Kilpennathur", "Lakshmi Narayanan", "+91 94431 20101", 60),
                centre("VGE-TN-02", "Villupuram Evening Academy", "Villupuram", "Vikravandi",
                        "8 Gandhi Salai, Vikravandi", "Senthil Kumar", "+91 94432 20102", 55),
                centre("VGE-TN-03", "Vellore Youth Study Centre", "Vellore", "Gudiyatham",
                        "22 Anna Nagar, Gudiyatham", "Anitha Rajendran", "+91 94433 20103", 50),
                centre("VGE-TN-04", "Cuddalore Coastal Study Hub", "Cuddalore", "Panruti",
                        "5 Kamarajar Road, Panruti", "Murugan Velu", "+91 94434 20104", 45)
        );
        return centreRepository.saveAll(list);
    }

    private EducationCentre centre(String code, String name, String district, String village,
                                   String address, String coordinator, String phone, int capacity) {
        EducationCentre c = new EducationCentre();
        c.setCode(code);
        c.setName(name);
        c.setDistrict(district);
        c.setVillageOrTown(village);
        c.setState("Tamil Nadu");
        c.setAddress(address);
        c.setCoordinatorName(coordinator);
        c.setContactPhone(phone);
        c.setCapacity(capacity);
        c.setActive(true);
        return c;
    }

    private List<LearningClass> seedClasses(List<EducationCentre> centres) {
        List<LearningClass> list = new ArrayList<>();
        List<String> coreSubjects = List.of("Mathematics", "English", "Tamil", "Science", "Digital Literacy");
        int idx = 1;
        for (EducationCentre c : centres) {
            LearningClass c1 = new LearningClass();
            c1.setCode("CLS-TN0" + idx + "-A");
            c1.setName("Grade 6-7 Foundation Batch");
            c1.setGradeLevel("Grade 6-7");
            c1.setCentreId(c.getId());
            c1.setSchedule("Mon-Sat 4:30 PM - 6:15 PM");
            c1.setAcademicYear("2026-2027");
            c1.setSubjects(coreSubjects);
            c1.setActive(true);

            LearningClass c2 = new LearningClass();
            c2.setCode("CLS-TN0" + idx + "-B");
            c2.setName("Grade 8-10 Board Prep Batch");
            c2.setGradeLevel("Grade 8-10");
            c2.setCentreId(c.getId());
            c2.setSchedule("Mon-Sat 5:30 PM - 7:30 PM");
            c2.setAcademicYear("2026-2027");
            c2.setSubjects(coreSubjects);
            c2.setActive(true);

            list.add(c1);
            list.add(c2);
            idx++;
        }
        return classRepository.saveAll(list);
    }

    private List<Volunteer> seedVolunteers(List<EducationCentre> centres, List<LearningClass> classes) {
        User u1 = createUser("kavitha.n@visions-ems.org", "Volunteer@2026", "Kavitha Natarajan", "+91 98412 33001", Role.VOLUNTEER);
        User u2 = createUser("arjun.m@visions-ems.org", "Volunteer@2026", "Arjun Manivannan", "+91 98412 33002", Role.VOLUNTEER);
        User u3 = createUser("meera.k@visions-ems.org", "Volunteer@2026", "Meera Krishnan", "+91 98412 33003", Role.VOLUNTEER);

        Volunteer v1 = buildVolunteer(u1, List.of(centres.get(0).getId(), centres.get(2).getId()),
                List.of(classes.get(0).getId(), classes.get(1).getId(), classes.get(4).getId()),
                List.of("Mathematics", "Science"), "B.Sc. Mathematics", LocalDate.now().minusMonths(8));

        Volunteer v2 = buildVolunteer(u2, List.of(centres.get(1).getId(), centres.get(3).getId()),
                List.of(classes.get(2).getId(), classes.get(3).getId(), classes.get(6).getId()),
                List.of("English", "Digital Literacy"), "B.E. Computer Science", LocalDate.now().minusMonths(5));

        Volunteer v3 = buildVolunteer(u3, List.of(centres.get(0).getId(), centres.get(1).getId()),
                List.of(classes.get(0).getId(), classes.get(2).getId()),
                List.of("Tamil", "English"), "M.A. Tamil Literature", LocalDate.now().minusMonths(3));

        List<Volunteer> saved = volunteerRepository.saveAll(List.of(v1, v2, v3));
        linkProfile(u1, saved.get(0).getId());
        linkProfile(u2, saved.get(1).getId());
        linkProfile(u3, saved.get(2).getId());
        return saved;
    }

    private Volunteer buildVolunteer(User u, List<String> centreIds, List<String> classIds,
                                     List<String> subjects, String qualification, LocalDate joined) {
        Volunteer v = new Volunteer();
        v.setVolunteerCode(codeGenerator.nextVolunteerCode());
        v.setUserId(u.getId());
        v.setFullName(u.getFullName());
        v.setEmail(u.getEmail());
        v.setPhone(u.getPhone());
        v.setAssignedCentreIds(centreIds);
        v.setAssignedClassIds(classIds);
        v.setSubjects(subjects);
        v.setQualification(qualification);
        v.setJoinedDate(joined);
        v.setStatus(VolunteerStatus.ACTIVE);
        return v;
    }

    private void linkProfile(User user, String profileId) {
        user.setProfileId(profileId);
        userRepository.save(user);
    }

    private List<Student> seedStudents(List<EducationCentre> centres, List<LearningClass> classes) {
        String[][] specs = {
                {"Divya Subramanian", "Female", "Kilpennathur", "Govt High School Kilpennathur", "Subramanian K", "+91 97890 10001", "divya.s@student.visions-ems.org"},
                {"Karthik Raj", "Male", "Vikravandi", "Govt Higher Secondary Vikravandi", "Rajendran M", "+91 97890 10002", "karthik.r@student.visions-ems.org"},
                {"Nandhini Vel", "Female", "Kilpennathur", "Panchayat Union Middle School", "Velmurugan P", "+91 97890 10003", null},
                {"Praveen Babu", "Male", "Sozhavaram", "Govt High School Kilpennathur", "Babu R", "+91 97890 10004", null},
                {"Deepika Arul", "Female", "Vikravandi", "St. Mary Aided High School", "Aruldas S", "+91 97890 10005", null},
                {"Surya Prakash", "Male", "Mundiyambakkam", "Govt Higher Secondary Vikravandi", "Prakash N", "+91 97890 10006", null},
                {"Keerthana Devi", "Female", "Gudiyatham", "Govt Girls High School Gudiyatham", "Devaraj V", "+91 97890 10007", null},
                {"Vigneshwaran T", "Male", "Gudiyatham", "Municipal Boys High School", "Thangavel K", "+91 97890 10008", null},
                {"Lavanya Moorthy", "Female", "Pernambut", "Govt Girls High School Gudiyatham", "Moorthy G", "+91 97890 10009", null},
                {"Harish Kumar", "Male", "Panruti", "Govt Boys High School Panruti", "Kumaresan D", "+91 97890 10010", null},
                {"Abinaya Selvam", "Female", "Panruti", "Govt Girls High School Panruti", "Selvam A", "+91 97890 10011", null},
                {"Dinesh Pandian", "Male", "Neyveli", "Panchayat Union Middle School", "Pandian C", "+91 97890 10012", null},
                {"Sangeetha Mani", "Female", "Kilpennathur", "Govt High School Kilpennathur", "Manickam S", "+91 97890 10013", null},
                {"Gokulakrishnan R", "Male", "Vikravandi", "Govt Higher Secondary Vikravandi", "Ramesh B", "+91 97890 10014", null},
                {"Tamilarasi K", "Female", "Gudiyatham", "Govt Girls High School Gudiyatham", "Kannan P", "+91 97890 10015", null},
                {"Santhosh Kumar", "Male", "Panruti", "Govt Boys High School Panruti", "Kumaravel M", "+91 97890 10016", null}
        };

        List<Student> students = new ArrayList<>();
        for (int i = 0; i < specs.length; i++) {
            String[] s = specs[i];
            int centreIndex = i % centres.size();
            int classIndex = centreIndex * 2 + (i % 2);

            Student st = new Student();
            st.setStudentCode(codeGenerator.nextStudentCode());
            st.setFullName(s[0]);
            st.setDateOfBirth(LocalDate.of(2011 + (i % 4), (i % 12) + 1, Math.min(25, i + 4)));
            st.setGender(s[1]);
            st.setCentreId(centres.get(centreIndex).getId());
            st.setClassId(classes.get(classIndex).getId());
            st.setVillage(s[2]);
            st.setSchoolName(s[3]);
            st.setGuardianName(s[4]);
            st.setGuardianPhone(s[5]);
            st.setEnrollmentDate(LocalDate.now().minusMonths(5 - (i % 5)).withDayOfMonth(5));
            st.setEnrollmentStatus(i == 15 ? EnrollmentStatus.INACTIVE : EnrollmentStatus.ACTIVE);
            st.setNotes("Active participant in evening remedial STEM & English sessions.");

            User portalUser = null;
            if (s[6] != null) {
                portalUser = createUser(s[6], "Student@2026", s[0], s[5], Role.STUDENT);
                st.setUserId(portalUser.getId());
            }
            Student saved = studentRepository.save(st);
            if (portalUser != null) {
                linkProfile(portalUser, saved.getId());
            }
            students.add(saved);
        }
        return students;
    }

    private void seedAttendance(List<Student> students, String markedByUserId) {
        List<Attendance> records = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int dayOffset = 0; dayOffset < 21; dayOffset++) {
            LocalDate date = today.minusDays(dayOffset);
            if (date.getDayOfWeek().getValue() == 7) {
                continue; // Sunday off
            }
            for (int i = 0; i < students.size(); i++) {
                Student st = students.get(i);
                if (st.getEnrollmentStatus() != EnrollmentStatus.ACTIVE) {
                    continue;
                }
                int selector = (i * 7 + dayOffset * 3) % 20;
                AttendanceStatus status = selector < 16 ? AttendanceStatus.PRESENT
                        : (selector < 18 ? AttendanceStatus.LATE : AttendanceStatus.ABSENT);

                Attendance a = new Attendance();
                a.setStudentId(st.getId());
                a.setCentreId(st.getCentreId());
                a.setClassId(st.getClassId());
                a.setDate(date);
                a.setStatus(status);
                a.setMarkedByUserId(markedByUserId);
                a.setRemarks(status == AttendanceStatus.ABSENT ? "Family agricultural work" : null);
                records.add(a);
            }
        }
        attendanceRepository.saveAll(records);
    }

    private void seedAssessmentsAndProgress(
            List<EducationCentre> centres, List<LearningClass> classes, List<Student> students, String userId
    ) {
        String[] subjects = {"Mathematics", "English", "Science", "Digital Literacy"};
        List<Assessment> assessments = new ArrayList<>();
        for (int i = 0; i < centres.size(); i++) {
            for (int j = 0; j < 2; j++) {
                String subject = subjects[(i + j) % subjects.length];
                Assessment a = new Assessment();
                a.setTitle("Term 1 " + subject + " Check-in");
                a.setSubject(subject);
                a.setCentreId(centres.get(i).getId());
                a.setClassId(classes.get(i * 2 + j).getId());
                a.setAssessmentDate(LocalDate.now().minusDays(14L + j * 7L));
                a.setMaxScore(100.0);
                a.setTerm("Term 1");
                a.setDescription("Diagnostic evaluation aligned with Tamil Nadu Samacheer Kalvi syllabus");
                a.setCreatedByUserId(userId);
                assessments.add(a);
            }
        }
        List<Assessment> savedAssessments = assessmentRepository.saveAll(assessments);

        List<StudentProgress> progressList = new ArrayList<>();
        for (int i = 0; i < students.size(); i++) {
            Student st = students.get(i);
            for (int s = 0; s < subjects.length; s++) {
                double score = 52.0 + ((i * 11 + s * 13) % 44);
                ProficiencyLevel level = score >= 85 ? ProficiencyLevel.ADVANCED
                        : (score >= 65 ? ProficiencyLevel.PROFICIENT
                        : (score >= 45 ? ProficiencyLevel.DEVELOPING : ProficiencyLevel.NEEDS_SUPPORT));

                StudentProgress p = new StudentProgress();
                p.setStudentId(st.getId());
                p.setCentreId(st.getCentreId());
                p.setClassId(st.getClassId());
                if (s == 0) {
                    savedAssessments.stream()
                            .filter(a -> a.getClassId().equals(st.getClassId()))
                            .findFirst()
                            .ifPresent(a -> p.setAssessmentId(a.getId()));
                }
                p.setSubject(subjects[s]);
                p.setAssessmentTitle("Unit " + (s + 1) + " Evaluation");
                p.setScore(score);
                p.setMaxScore(100.0);
                p.setPercentage(score);
                p.setProficiencyLevel(level);
                p.setObservation(score >= 75
                        ? "Consistent problem-solving accuracy and active peer participation."
                        : "Improving steadily; recommended 15 minutes extra practice after class.");
                p.setRecordedDate(LocalDate.now().minusDays(5L * (s + 1)));
                p.setRecordedByUserId(userId);
                progressList.add(p);
            }
        }
        progressRepository.saveAll(progressList);
    }

    private void seedNotificationsAndLogs(User admin, List<Volunteer> volunteers, List<Student> students) {
        Notification n1 = new Notification();
        n1.setTargetRole(Role.ADMIN.name());
        n1.setTitle("Sample Development Dataset Loaded");
        n1.setMessage("Fictional Tamil Nadu learning centres, volunteers, and student records are active for testing.");
        n1.setType(NotificationType.SYSTEM);

        Notification n2 = new Notification();
        n2.setRecipientUserId(volunteers.get(0).getUserId());
        n2.setTitle("Daily Attendance Reminder");
        n2.setMessage("Please verify evening batch attendance for Tiruvannamalai Learning Hub.");
        n2.setType(NotificationType.ATTENDANCE_ALERT);

        Notification n3 = new Notification();
        n3.setRecipientUserId(students.get(0).getUserId());
        n3.setTitle("Term 1 Progress Published");
        n3.setMessage("Your Mathematics and Science unit evaluation feedback is now available.");
        n3.setType(NotificationType.PROGRESS_UPDATE);

        notificationRepository.saveAll(List.of(n1, n2, n3));

        ActivityLog l1 = new ActivityLog();
        l1.setActorUserId(admin.getId());
        l1.setActorEmail(admin.getEmail());
        l1.setActorRole(admin.getRole().name());
        l1.setAction("SYSTEM_SEEDED");
        l1.setEntityType("System");
        l1.setEntityId("seed");
        l1.setSummary("Initialized development environment with fictional sample data");
        l1.setMetadata(Map.of("centres", 4, "students", students.size()));
        activityLogRepository.save(l1);
    }
}
