package org.visions.ems.service;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.visions.ems.entity.Attendance;
import org.visions.ems.entity.EnrollmentStatus;
import org.visions.ems.entity.Student;
import org.visions.ems.entity.StudentProgress;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.util.CsvExportUtil;
import org.visions.ems.util.LogSanitizer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final MongoTemplate mongoTemplate;
    private final StudentRepository studentRepository;
    private final StudentService studentService;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;

    public ReportService(
            MongoTemplate mongoTemplate,
            StudentRepository studentRepository,
            StudentService studentService,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService
    ) {
        this.mongoTemplate = mongoTemplate;
        this.studentRepository = studentRepository;
        this.studentService = studentService;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
    }

    public byte[] exportAttendanceCsv(
            LocalDate dateFrom, LocalDate dateTo, String centreId, String classId, String studentId
    ) {
        List<Criteria> filters = new ArrayList<>();
        applyCentreScope(filters, centreId);
        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (studentId != null && !studentId.isBlank()) {
            filters.add(Criteria.where("studentId").is(studentId));
        }
        if (dateFrom != null || dateTo != null) {
            Criteria range = Criteria.where("date");
            if (dateFrom != null && dateTo != null) range = range.gte(dateFrom).lte(dateTo);
            else if (dateFrom != null) range = range.gte(dateFrom);
            else range = range.lte(dateTo);
            filters.add(range);
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        query.with(Sort.by(Sort.Direction.DESC, "date"));

        List<Attendance> records = mongoTemplate.find(query, Attendance.class);
        Map<String, Student> students = studentMap();
        Map<String, String> centres = studentService.centreNameMap();
        Map<String, String> classes = studentService.classNameMap();

        List<String> headers = List.of(
                "Date", "Student Code", "Student Name", "Centre", "Class", "Status", "Remarks"
        );
        List<List<Object>> rows = records.stream().map(r -> {
            Student s = students.get(r.getStudentId());
            return List.<Object>of(
                    r.getDate(),
                    s != null ? s.getStudentCode() : "",
                    s != null ? s.getFullName() : "Unknown",
                    centres.getOrDefault(r.getCentreId(), ""),
                    classes.getOrDefault(r.getClassId(), ""),
                    r.getStatus(),
                    r.getRemarks() != null ? r.getRemarks() : ""
            );
        }).toList();

        activityLogService.recordCurrentActor("REPORT_EXPORTED", "AttendanceReport", "csv",
                "Exported attendance CSV (" + rows.size() + " rows)", Map.of("rows", rows.size()));
        return CsvExportUtil.writeCsv(headers, rows);
    }

    public byte[] exportStudentsCsv(String centreId, String classId, EnrollmentStatus status) {
        List<Criteria> filters = new ArrayList<>();
        applyCentreScope(filters, centreId);
        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (status != null) {
            filters.add(Criteria.where("enrollmentStatus").is(status));
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        query.with(Sort.by(Sort.Direction.ASC, "studentCode"));

        List<Student> students = mongoTemplate.find(query, Student.class);
        Map<String, String> centres = studentService.centreNameMap();
        Map<String, String> classes = studentService.classNameMap();
        boolean maskContact = !accessScopeService.isAdmin();

        List<String> headers = List.of(
                "Student Code", "Full Name", "Gender", "Centre", "Class",
                "Village", "School", "Guardian Name", "Guardian Contact", "Enrollment Date", "Status"
        );
        List<List<Object>> rows = students.stream().map(s -> List.<Object>of(
                s.getStudentCode(),
                s.getFullName(),
                s.getGender() != null ? s.getGender() : "",
                centres.getOrDefault(s.getCentreId(), ""),
                classes.getOrDefault(s.getClassId(), ""),
                s.getVillage() != null ? s.getVillage() : "",
                s.getSchoolName() != null ? s.getSchoolName() : "",
                s.getGuardianName() != null ? s.getGuardianName() : "",
                s.getGuardianPhone() != null
                        ? (maskContact ? LogSanitizer.maskPhone(s.getGuardianPhone()) : s.getGuardianPhone())
                        : "",
                s.getEnrollmentDate() != null ? s.getEnrollmentDate() : "",
                s.getEnrollmentStatus()
        )).toList();

        activityLogService.recordCurrentActor("REPORT_EXPORTED", "StudentReport", "csv",
                "Exported student directory CSV (" + rows.size() + " rows)", Map.of("rows", rows.size()));
        return CsvExportUtil.writeCsv(headers, rows);
    }

    public byte[] exportProgressCsv(
            LocalDate dateFrom, LocalDate dateTo, String centreId, String classId, String studentId, String subject
    ) {
        List<Criteria> filters = new ArrayList<>();
        applyCentreScope(filters, centreId);
        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (studentId != null && !studentId.isBlank()) {
            filters.add(Criteria.where("studentId").is(studentId));
        }
        if (subject != null && !subject.isBlank()) {
            filters.add(Criteria.where("subject").is(subject.trim()));
        }
        if (dateFrom != null || dateTo != null) {
            Criteria range = Criteria.where("recordedDate");
            if (dateFrom != null && dateTo != null) range = range.gte(dateFrom).lte(dateTo);
            else if (dateFrom != null) range = range.gte(dateFrom);
            else range = range.lte(dateTo);
            filters.add(range);
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        query.with(Sort.by(Sort.Direction.DESC, "recordedDate"));

        List<StudentProgress> records = mongoTemplate.find(query, StudentProgress.class);
        Map<String, Student> students = studentMap();
        Map<String, String> centres = studentService.centreNameMap();
        Map<String, String> classes = studentService.classNameMap();

        List<String> headers = List.of(
                "Recorded Date", "Student Code", "Student Name", "Centre", "Class",
                "Subject", "Assessment", "Score", "Max Score", "Percentage", "Proficiency", "Observation"
        );
        List<List<Object>> rows = records.stream().map(p -> {
            Student s = students.get(p.getStudentId());
            return List.<Object>of(
                    p.getRecordedDate(),
                    s != null ? s.getStudentCode() : "",
                    s != null ? s.getFullName() : "Unknown",
                    centres.getOrDefault(p.getCentreId(), ""),
                    classes.getOrDefault(p.getClassId(), ""),
                    p.getSubject(),
                    p.getAssessmentTitle(),
                    p.getScore(),
                    p.getMaxScore(),
                    p.getPercentage() + "%",
                    p.getProficiencyLevel(),
                    p.getObservation() != null ? p.getObservation() : ""
            );
        }).toList();

        activityLogService.recordCurrentActor("REPORT_EXPORTED", "ProgressReport", "csv",
                "Exported academic progress CSV (" + rows.size() + " rows)", Map.of("rows", rows.size()));
        return CsvExportUtil.writeCsv(headers, rows);
    }

    private void applyCentreScope(List<Criteria> filters, String centreId) {
        Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
        if (allowed.isPresent()) {
            if (centreId != null && !centreId.isBlank()) {
                accessScopeService.assertCanAccessCentre(centreId);
                filters.add(Criteria.where("centreId").is(centreId));
            } else {
                filters.add(Criteria.where("centreId").in(allowed.get()));
            }
        } else if (centreId != null && !centreId.isBlank()) {
            filters.add(Criteria.where("centreId").is(centreId));
        }
    }

    private Map<String, Student> studentMap() {
        return studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, s -> s, (a, b) -> a));
    }
}
