package org.visions.ems.service;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.AttendanceDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.entity.Attendance;
import org.visions.ems.entity.AttendanceStatus;
import org.visions.ems.entity.Student;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.AttendanceRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.security.UserPrincipal;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final StudentService studentService;
    private final MongoTemplate mongoTemplate;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            StudentService studentService,
            MongoTemplate mongoTemplate,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService
    ) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.studentService = studentService;
        this.mongoTemplate = mongoTemplate;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
    }

    public PagedResponse<AttendanceResponse> listAttendance(
            LocalDate date, LocalDate startDate, LocalDate endDate,
            String centreId, String classId, String studentId, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "date").and(Sort.by(Sort.Direction.DESC, "updatedAt")));

        List<Criteria> filters = new ArrayList<>();
        if (accessScopeService.isStudent()) {
            Student me = accessScopeService.getCurrentStudentProfile();
            filters.add(Criteria.where("studentId").is(me.getId()));
        } else {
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
            if (studentId != null && !studentId.isBlank()) {
                Student student = studentRepository.findById(studentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
                accessScopeService.assertCanReadStudent(student);
                filters.add(Criteria.where("studentId").is(studentId));
            }
        }

        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (date != null) {
            filters.add(Criteria.where("date").is(date));
        } else if (startDate != null || endDate != null) {
            Criteria range = Criteria.where("date");
            if (startDate != null && endDate != null) {
                range = range.gte(startDate).lte(endDate);
            } else if (startDate != null) {
                range = range.gte(startDate);
            } else {
                range = range.lte(endDate);
            }
            filters.add(range);
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        long total = mongoTemplate.count(query, Attendance.class);
        query.with(pageable);
        List<Attendance> rows = mongoTemplate.find(query, Attendance.class);

        Map<String, Student> studentMap = studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, s -> s, (a, b) -> a));
        Map<String, String> centreNames = studentService.centreNameMap();
        Map<String, String> classNames = studentService.classNameMap();

        List<AttendanceResponse> responses = rows.stream()
                .map(a -> toResponse(a, studentMap.get(a.getStudentId()), centreNames, classNames))
                .toList();
        return PagedResponse.from(new PageImpl<>(responses, pageable, total));
    }

    public AttendanceResponse markSingle(AttendanceRequest request) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanManageStudentAcademicRecords(student);

        if (attendanceRepository.existsByStudentIdAndDate(student.getId(), request.date())) {
            throw new ConflictException("Attendance already recorded for student "
                    + student.getStudentCode() + " on " + request.date());
        }

        UserPrincipal actor = accessScopeService.currentPrincipal();
        Attendance record = new Attendance();
        record.setStudentId(student.getId());
        record.setCentreId(student.getCentreId());
        record.setClassId(student.getClassId());
        record.setDate(request.date());
        record.setStatus(request.status());
        record.setRemarks(request.remarks() != null ? request.remarks().trim() : null);
        record.setMarkedByUserId(actor.getId());

        Attendance saved = attendanceRepository.save(record);
        activityLogService.recordCurrentActor("ATTENDANCE_MARKED", "Attendance", saved.getId(),
                "Marked " + saved.getStatus() + " for " + student.getStudentCode() + " on " + saved.getDate(),
                Map.of("date", saved.getDate().toString(), "status", saved.getStatus().name()));

        return toResponse(saved, student, studentService.centreNameMap(), studentService.classNameMap());
    }

    public List<AttendanceResponse> markBulk(BulkAttendanceRequest request) {
        accessScopeService.assertCanAccessCentre(request.centreId());
        UserPrincipal actor = accessScopeService.currentPrincipal();

        List<String> studentIds = request.records().stream().map(BulkAttendanceItem::studentId).distinct().toList();
        Map<String, Student> studentMap = studentRepository.findAllById(studentIds).stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        if (studentMap.size() != studentIds.size()) {
            throw new BadRequestException("One or more students in bulk attendance request were not found");
        }

        List<Attendance> toSave = new ArrayList<>();
        for (BulkAttendanceItem item : request.records()) {
            Student student = studentMap.get(item.studentId());
            accessScopeService.assertCanManageStudentAcademicRecords(student);

            // Idempotent upsert per (studentId, date) so bulk submission updates existing daily entry instead of duplicating
            Attendance record = attendanceRepository.findByStudentIdAndDate(student.getId(), request.date())
                    .orElseGet(Attendance::new);
            record.setStudentId(student.getId());
            record.setCentreId(student.getCentreId());
            record.setClassId(student.getClassId());
            record.setDate(request.date());
            record.setStatus(item.status());
            record.setRemarks(item.remarks() != null ? item.remarks().trim() : null);
            record.setMarkedByUserId(actor.getId());
            toSave.add(record);
        }

        List<Attendance> saved = attendanceRepository.saveAll(toSave);
        activityLogService.recordCurrentActor("BULK_ATTENDANCE_SAVED", "Attendance", request.classId(),
                "Saved bulk attendance (" + saved.size() + " students) for " + request.date(),
                Map.of("date", request.date().toString(), "count", saved.size()));

        Map<String, String> centreNames = studentService.centreNameMap();
        Map<String, String> classNames = studentService.classNameMap();
        return saved.stream()
                .map(a -> toResponse(a, studentMap.get(a.getStudentId()), centreNames, classNames))
                .toList();
    }

    public AttendanceResponse updateAttendance(String id, AttendanceUpdateRequest request) {
        Attendance record = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found"));
        Student student = studentRepository.findById(record.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanManageStudentAcademicRecords(student);

        record.setStatus(request.status());
        record.setRemarks(request.remarks() != null ? request.remarks().trim() : null);
        record.setMarkedByUserId(accessScopeService.currentPrincipal().getId());
        Attendance saved = attendanceRepository.save(record);

        activityLogService.recordCurrentActor("ATTENDANCE_UPDATED", "Attendance", saved.getId(),
                "Updated attendance for " + student.getStudentCode() + " on " + saved.getDate() + " to " + saved.getStatus(),
                Map.of("status", saved.getStatus().name()));

        return toResponse(saved, student, studentService.centreNameMap(), studentService.classNameMap());
    }

    public MonthlyAttendanceSummary getMonthlySummary(int year, int month, String centreId, String studentId) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Attendance> records;
        if (accessScopeService.isStudent()) {
            Student me = accessScopeService.getCurrentStudentProfile();
            records = attendanceRepository.findByStudentIdAndDateBetweenOrderByDateDesc(me.getId(), start, end);
        } else if (studentId != null && !studentId.isBlank()) {
            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
            accessScopeService.assertCanReadStudent(student);
            records = attendanceRepository.findByStudentIdAndDateBetweenOrderByDateDesc(studentId, start, end);
        } else if (centreId != null && !centreId.isBlank()) {
            accessScopeService.assertCanAccessCentre(centreId);
            records = attendanceRepository.findByCentreIdInAndDateBetween(List.of(centreId), start, end);
        } else {
            Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
            records = allowed.isEmpty()
                    ? attendanceRepository.findByDateBetween(start, end)
                    : attendanceRepository.findByCentreIdInAndDateBetween(allowed.get(), start, end);
        }

        long total = records.size();
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        double pct = total == 0 ? 0.0 : Math.round(((present + late) * 1000.0) / total) / 10.0;

        return new MonthlyAttendanceSummary(year, month, total, present, late, absent, pct);
    }

    private AttendanceResponse toResponse(
            Attendance a, Student student, Map<String, String> centreNames, Map<String, String> classNames
    ) {
        return new AttendanceResponse(
                a.getId(),
                a.getStudentId(),
                student != null ? student.getStudentCode() : "",
                student != null ? student.getFullName() : "Unknown Student",
                a.getCentreId(),
                centreNames.getOrDefault(a.getCentreId(), "Unknown Centre"),
                a.getClassId(),
                classNames.getOrDefault(a.getClassId(), "Unknown Class"),
                a.getDate(),
                a.getStatus(),
                a.getRemarks(),
                a.getMarkedByUserId(),
                a.getUpdatedAt()
        );
    }
}
