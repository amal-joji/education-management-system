package org.visions.ems.service;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.AcademicDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.entity.*;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.AssessmentRepository;
import org.visions.ems.repository.LearningClassRepository;
import org.visions.ems.repository.StudentProgressRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.security.AccessScopeService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AcademicService {

    private final AssessmentRepository assessmentRepository;
    private final StudentProgressRepository progressRepository;
    private final StudentRepository studentRepository;
    private final LearningClassRepository classRepository;
    private final StudentService studentService;
    private final MongoTemplate mongoTemplate;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public AcademicService(
            AssessmentRepository assessmentRepository,
            StudentProgressRepository progressRepository,
            StudentRepository studentRepository,
            LearningClassRepository classRepository,
            StudentService studentService,
            MongoTemplate mongoTemplate,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.assessmentRepository = assessmentRepository;
        this.progressRepository = progressRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.studentService = studentService;
        this.mongoTemplate = mongoTemplate;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    public PagedResponse<AssessmentResponse> listAssessments(String centreId, String classId, String subject, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "assessmentDate"));

        List<Criteria> filters = new ArrayList<>();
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

        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (subject != null && !subject.isBlank()) {
            filters.add(Criteria.where("subject").is(subject.trim()));
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        long total = mongoTemplate.count(query, Assessment.class);
        query.with(pageable);
        List<Assessment> list = mongoTemplate.find(query, Assessment.class);

        Map<String, String> centreNames = studentService.centreNameMap();
        Map<String, String> classNames = studentService.classNameMap();
        List<AssessmentResponse> mapped = list.stream()
                .map(a -> toAssessmentResponse(a, centreNames, classNames))
                .toList();
        return PagedResponse.from(new PageImpl<>(mapped, pageable, total));
    }

    public AssessmentResponse createAssessment(AssessmentRequest request) {
        accessScopeService.assertCanAccessCentre(request.centreId());
        LearningClass cls = classRepository.findById(request.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
        if (!request.centreId().equals(cls.getCentreId())) {
            throw new BadRequestException("Class does not belong to the selected centre");
        }

        Assessment assessment = new Assessment();
        assessment.setTitle(request.title().trim());
        assessment.setSubject(request.subject().trim());
        assessment.setCentreId(request.centreId());
        assessment.setClassId(request.classId());
        assessment.setAssessmentDate(request.assessmentDate());
        assessment.setMaxScore(request.maxScore());
        assessment.setTerm(request.term() != null ? request.term().trim() : "Term 1");
        assessment.setDescription(request.description() != null ? request.description().trim() : null);
        assessment.setCreatedByUserId(accessScopeService.currentPrincipal().getId());

        Assessment saved = assessmentRepository.save(assessment);
        activityLogService.recordCurrentActor("ASSESSMENT_CREATED", "Assessment", saved.getId(),
                "Created assessment " + saved.getTitle() + " (" + saved.getSubject() + ")",
                Map.of("subject", saved.getSubject()));

        return toAssessmentResponse(saved, studentService.centreNameMap(), studentService.classNameMap());
    }

    public void deleteAssessment(String id) {
        Assessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
        accessScopeService.assertCanAccessCentre(assessment.getCentreId());
        assessmentRepository.delete(assessment);
        activityLogService.recordCurrentActor("ASSESSMENT_DELETED", "Assessment", id,
                "Deleted assessment " + assessment.getTitle(), Map.of());
    }

    public PagedResponse<ProgressResponse> listProgress(
            String studentId, String centreId, String classId, String subject, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "recordedDate").and(Sort.by(Sort.Direction.DESC, "createdAt")));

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
        if (subject != null && !subject.isBlank()) {
            filters.add(Criteria.where("subject").is(subject.trim()));
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        long total = mongoTemplate.count(query, StudentProgress.class);
        query.with(pageable);
        List<StudentProgress> list = mongoTemplate.find(query, StudentProgress.class);

        Map<String, Student> studentMap = studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, s -> s, (a, b) -> a));
        Map<String, String> centreNames = studentService.centreNameMap();
        Map<String, String> classNames = studentService.classNameMap();

        List<ProgressResponse> mapped = list.stream()
                .map(p -> toProgressResponse(p, studentMap.get(p.getStudentId()), centreNames, classNames))
                .toList();
        return PagedResponse.from(new PageImpl<>(mapped, pageable, total));
    }

    public ProgressResponse recordProgress(ProgressRequest request) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanManageStudentAcademicRecords(student);

        if (request.score() > request.maxScore()) {
            throw new BadRequestException("Score cannot exceed maximum score");
        }
        if (request.assessmentId() != null && !request.assessmentId().isBlank()) {
            if (progressRepository.findByStudentIdAndAssessmentId(student.getId(), request.assessmentId()).isPresent()) {
                throw new ConflictException("A progress score for this assessment has already been recorded for this student");
            }
        }

        StudentProgress progress = new StudentProgress();
        progress.setStudentId(student.getId());
        progress.setCentreId(student.getCentreId());
        progress.setClassId(student.getClassId());
        progress.setAssessmentId(request.assessmentId() != null && !request.assessmentId().isBlank() ? request.assessmentId() : null);
        progress.setSubject(request.subject().trim());
        progress.setAssessmentTitle(request.assessmentTitle().trim());
        progress.setScore(request.score());
        progress.setMaxScore(request.maxScore());
        double pct = Math.round((request.score() * 1000.0) / request.maxScore()) / 10.0;
        progress.setPercentage(pct);
        progress.setProficiencyLevel(request.proficiencyLevel() != null ? request.proficiencyLevel() : deriveProficiency(pct));
        progress.setObservation(request.observation() != null ? request.observation().trim() : null);
        progress.setRecordedDate(request.recordedDate() != null ? request.recordedDate() : LocalDate.now());
        progress.setRecordedByUserId(accessScopeService.currentPrincipal().getId());

        StudentProgress saved = progressRepository.save(progress);
        if (student.getUserId() != null) {
            notificationService.notifyUser(student.getUserId(),
                    "New Academic Progress Update",
                    saved.getSubject() + " - " + saved.getAssessmentTitle() + ": " + saved.getPercentage() + "%",
                    NotificationType.PROGRESS_UPDATE);
        }
        activityLogService.recordCurrentActor("PROGRESS_RECORDED", "StudentProgress", saved.getId(),
                "Recorded " + saved.getSubject() + " progress for " + student.getStudentCode(),
                Map.of("subject", saved.getSubject(), "percentage", saved.getPercentage()));

        return toProgressResponse(saved, student, studentService.centreNameMap(), studentService.classNameMap());
    }

    public ProgressResponse updateProgress(String id, ProgressRequest request) {
        StudentProgress progress = progressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Progress record not found"));
        Student student = studentRepository.findById(progress.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanManageStudentAcademicRecords(student);

        if (request.score() > request.maxScore()) {
            throw new BadRequestException("Score cannot exceed maximum score");
        }

        progress.setSubject(request.subject().trim());
        progress.setAssessmentTitle(request.assessmentTitle().trim());
        progress.setScore(request.score());
        progress.setMaxScore(request.maxScore());
        double pct = Math.round((request.score() * 1000.0) / request.maxScore()) / 10.0;
        progress.setPercentage(pct);
        progress.setProficiencyLevel(request.proficiencyLevel() != null ? request.proficiencyLevel() : deriveProficiency(pct));
        progress.setObservation(request.observation() != null ? request.observation().trim() : null);
        if (request.recordedDate() != null) {
            progress.setRecordedDate(request.recordedDate());
        }

        StudentProgress saved = progressRepository.save(progress);
        activityLogService.recordCurrentActor("PROGRESS_UPDATED", "StudentProgress", saved.getId(),
                "Updated " + saved.getSubject() + " progress for " + student.getStudentCode(),
                Map.of("percentage", saved.getPercentage()));

        return toProgressResponse(saved, student, studentService.centreNameMap(), studentService.classNameMap());
    }

    public void deleteProgress(String id) {
        StudentProgress progress = progressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Progress record not found"));
        Student student = studentRepository.findById(progress.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanManageStudentAcademicRecords(student);
        progressRepository.delete(progress);
        activityLogService.recordCurrentActor("PROGRESS_DELETED", "StudentProgress", id,
                "Deleted progress record for " + student.getStudentCode(), Map.of());
    }

    private ProficiencyLevel deriveProficiency(double pct) {
        if (pct >= 85.0) return ProficiencyLevel.ADVANCED;
        if (pct >= 65.0) return ProficiencyLevel.PROFICIENT;
        if (pct >= 45.0) return ProficiencyLevel.DEVELOPING;
        return ProficiencyLevel.NEEDS_SUPPORT;
    }

    private AssessmentResponse toAssessmentResponse(
            Assessment a, Map<String, String> centreNames, Map<String, String> classNames
    ) {
        return new AssessmentResponse(
                a.getId(), a.getTitle(), a.getSubject(), a.getCentreId(),
                centreNames.getOrDefault(a.getCentreId(), "Unknown Centre"),
                a.getClassId(), classNames.getOrDefault(a.getClassId(), "Unknown Class"),
                a.getAssessmentDate(), a.getMaxScore(), a.getTerm(), a.getDescription(), a.getCreatedAt()
        );
    }

    private ProgressResponse toProgressResponse(
            StudentProgress p, Student student, Map<String, String> centreNames, Map<String, String> classNames
    ) {
        return new ProgressResponse(
                p.getId(), p.getStudentId(),
                student != null ? student.getStudentCode() : "",
                student != null ? student.getFullName() : "Unknown Student",
                p.getCentreId(), centreNames.getOrDefault(p.getCentreId(), "Unknown Centre"),
                p.getClassId(), classNames.getOrDefault(p.getClassId(), "Unknown Class"),
                p.getAssessmentId(), p.getSubject(), p.getAssessmentTitle(),
                p.getScore(), p.getMaxScore(), p.getPercentage(),
                p.getProficiencyLevel(), p.getObservation(), p.getRecordedDate(), p.getCreatedAt()
        );
    }
}
