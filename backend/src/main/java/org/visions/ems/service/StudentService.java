package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.dto.StudentDtos.*;
import org.visions.ems.entity.*;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.EducationCentreRepository;
import org.visions.ems.repository.LearningClassRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.repository.UserRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.util.CodeGenerator;
import org.visions.ems.util.LogSanitizer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final EducationCentreRepository centreRepository;
    private final LearningClassRepository classRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final CodeGenerator codeGenerator;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;

    public StudentService(
            StudentRepository studentRepository,
            EducationCentreRepository centreRepository,
            LearningClassRepository classRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate,
            PasswordEncoder passwordEncoder,
            CodeGenerator codeGenerator,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService
    ) {
        this.studentRepository = studentRepository;
        this.centreRepository = centreRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
        this.passwordEncoder = passwordEncoder;
        this.codeGenerator = codeGenerator;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
    }

    public PagedResponse<StudentResponse> listStudents(
            String q, String centreId, String classId, EnrollmentStatus status, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.ASC, "fullName"));

        List<Criteria> filters = new ArrayList<>();
        Optional<List<String>> allowedCentres = accessScopeService.getAllowedCentreIds();
        if (allowedCentres.isPresent()) {
            List<String> scoped = allowedCentres.get();
            if (scoped.isEmpty()) {
                return PagedResponse.from(Page.empty(pageable));
            }
            if (centreId != null && !centreId.isBlank()) {
                accessScopeService.assertCanAccessCentre(centreId);
                filters.add(Criteria.where("centreId").is(centreId));
            } else {
                filters.add(Criteria.where("centreId").in(scoped));
            }
        } else if (centreId != null && !centreId.isBlank()) {
            filters.add(Criteria.where("centreId").is(centreId));
        }

        if (classId != null && !classId.isBlank()) {
            filters.add(Criteria.where("classId").is(classId));
        }
        if (status != null) {
            filters.add(Criteria.where("enrollmentStatus").is(status));
        }
        if (q != null && !q.isBlank()) {
            String escaped = Pattern.quote(q.trim());
            filters.add(new Criteria().orOperator(
                    Criteria.where("fullName").regex(escaped, "i"),
                    Criteria.where("studentCode").regex(escaped, "i"),
                    Criteria.where("village").regex(escaped, "i")
            ));
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        long total = mongoTemplate.count(query, Student.class);
        query.with(pageable);
        List<Student> students = mongoTemplate.find(query, Student.class);

        Map<String, String> centreNames = centreNameMap();
        Map<String, String> classNames = classNameMap();
        boolean maskSensitive = !accessScopeService.isAdmin();

        List<StudentResponse> mapped = students.stream()
                .map(s -> toResponse(s, centreNames, classNames, maskSensitive))
                .toList();
        return PagedResponse.from(new PageImpl<>(mapped, pageable, total));
    }

    public StudentResponse getStudent(String id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        accessScopeService.assertCanReadStudent(student);
        boolean maskSensitive = !accessScopeService.isAdmin() && !accessScopeService.isStudent();
        return toResponse(student, centreNameMap(), classNameMap(), maskSensitive);
    }

    public StudentResponse getMyStudentProfile() {
        Student student = accessScopeService.getCurrentStudentProfile();
        return toResponse(student, centreNameMap(), classNameMap(), false);
    }

    public StudentResponse createStudent(CreateStudentRequest request) {
        EducationCentre centre = centreRepository.findById(request.centreId())
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        LearningClass cls = classRepository.findById(request.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
        if (!centre.getId().equals(cls.getCentreId())) {
            throw new BadRequestException("Selected class does not belong to the selected education centre");
        }

        Student student = new Student();
        student.setStudentCode(codeGenerator.nextStudentCode());
        student.setFullName(request.fullName().trim());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender() != null ? request.gender().trim() : null);
        student.setCentreId(centre.getId());
        student.setClassId(cls.getId());
        student.setGuardianName(request.guardianName() != null ? request.guardianName().trim() : null);
        student.setGuardianPhone(request.guardianPhone() != null ? request.guardianPhone().trim() : null);
        student.setVillage(request.village() != null ? request.village().trim() : null);
        student.setSchoolName(request.schoolName() != null ? request.schoolName().trim() : null);
        student.setEnrollmentDate(request.enrollmentDate() != null ? request.enrollmentDate() : LocalDate.now());
        student.setEnrollmentStatus(request.enrollmentStatus() != null ? request.enrollmentStatus() : EnrollmentStatus.ACTIVE);
        student.setNotes(request.notes() != null ? request.notes().trim() : null);

        User linkedUser = null;
        if (request.loginEmail() != null && !request.loginEmail().isBlank()) {
            String email = request.loginEmail().trim().toLowerCase();
            if (userRepository.existsByEmailIgnoreCase(email)) {
                throw new ConflictException("A user with email " + email + " already exists");
            }
            if (request.loginPassword() == null || request.loginPassword().isBlank()) {
                throw new BadRequestException("Login password is required when creating a student portal account");
            }
            linkedUser = new User();
            linkedUser.setEmail(email);
            linkedUser.setPasswordHash(passwordEncoder.encode(request.loginPassword()));
            linkedUser.setFullName(student.getFullName());
            linkedUser.setRole(Role.STUDENT);
            linkedUser.setActive(student.getEnrollmentStatus() == EnrollmentStatus.ACTIVE);
            linkedUser = userRepository.save(linkedUser);
            student.setUserId(linkedUser.getId());
        }

        Student saved = studentRepository.save(student);
        if (linkedUser != null) {
            linkedUser.setProfileId(saved.getId());
            userRepository.save(linkedUser);
        }

        activityLogService.recordCurrentActor("STUDENT_REGISTERED", "Student", saved.getId(),
                "Registered student " + saved.getStudentCode() + " at " + centre.getName(),
                Map.of("centreCode", centre.getCode(), "studentCode", saved.getStudentCode()));

        return toResponse(saved, Map.of(centre.getId(), centre.getName()), Map.of(cls.getId(), cls.getName()), false);
    }

    public StudentResponse updateStudent(String id, UpdateStudentRequest request) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        EducationCentre centre = centreRepository.findById(request.centreId())
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        LearningClass cls = classRepository.findById(request.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
        if (!centre.getId().equals(cls.getCentreId())) {
            throw new BadRequestException("Selected class does not belong to the selected education centre");
        }

        student.setFullName(request.fullName().trim());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender() != null ? request.gender().trim() : null);
        student.setCentreId(centre.getId());
        student.setClassId(cls.getId());
        student.setGuardianName(request.guardianName() != null ? request.guardianName().trim() : null);
        student.setGuardianPhone(request.guardianPhone() != null ? request.guardianPhone().trim() : null);
        student.setVillage(request.village() != null ? request.village().trim() : null);
        student.setSchoolName(request.schoolName() != null ? request.schoolName().trim() : null);
        if (request.enrollmentStatus() != null) {
            student.setEnrollmentStatus(request.enrollmentStatus());
        }
        student.setNotes(request.notes() != null ? request.notes().trim() : null);

        Student saved = studentRepository.save(student);
        if (saved.getUserId() != null) {
            userRepository.findById(saved.getUserId()).ifPresent(u -> {
                u.setFullName(saved.getFullName());
                u.setActive(saved.getEnrollmentStatus() == EnrollmentStatus.ACTIVE);
                userRepository.save(u);
            });
        }

        activityLogService.recordCurrentActor("STUDENT_UPDATED", "Student", saved.getId(),
                "Updated profile for " + saved.getStudentCode(),
                Map.of("studentCode", saved.getStudentCode(), "status", saved.getEnrollmentStatus().name()));

        return toResponse(saved, Map.of(centre.getId(), centre.getName()), Map.of(cls.getId(), cls.getName()), false);
    }

    public Map<String, String> centreNameMap() {
        return centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
    }

    public Map<String, String> classNameMap() {
        return classRepository.findAll().stream()
                .collect(Collectors.toMap(LearningClass::getId, LearningClass::getName, (a, b) -> a));
    }

    private StudentResponse toResponse(
            Student s, Map<String, String> centreNames, Map<String, String> classNames, boolean maskSensitive
    ) {
        String guardianPhone = maskSensitive && s.getGuardianPhone() != null
                ? LogSanitizer.maskPhone(s.getGuardianPhone())
                : s.getGuardianPhone();

        return new StudentResponse(
                s.getId(),
                s.getStudentCode(),
                s.getUserId(),
                s.getFullName(),
                s.getDateOfBirth(),
                s.getGender(),
                s.getCentreId(),
                centreNames.getOrDefault(s.getCentreId(), "Unknown Centre"),
                s.getClassId(),
                classNames.getOrDefault(s.getClassId(), "Unknown Class"),
                s.getGuardianName(),
                guardianPhone,
                s.getVillage(),
                s.getSchoolName(),
                s.getEnrollmentDate(),
                s.getEnrollmentStatus(),
                s.getNotes(),
                s.getCreatedAt()
        );
    }
}
