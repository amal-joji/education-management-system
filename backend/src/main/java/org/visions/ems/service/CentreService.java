package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.CentreDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.entity.EducationCentre;
import org.visions.ems.entity.LearningClass;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.EducationCentreRepository;
import org.visions.ems.repository.LearningClassRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.security.AccessScopeService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CentreService {

    private final EducationCentreRepository centreRepository;
    private final LearningClassRepository classRepository;
    private final StudentRepository studentRepository;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;

    public CentreService(
            EducationCentreRepository centreRepository,
            LearningClassRepository classRepository,
            StudentRepository studentRepository,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService
    ) {
        this.centreRepository = centreRepository;
        this.classRepository = classRepository;
        this.studentRepository = studentRepository;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
    }

    public PagedResponse<CentreResponse> listCentres(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.ASC, "name"));
        Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
        Page<EducationCentre> centres = allowed.isEmpty()
                ? centreRepository.findAll(pageable)
                : centreRepository.findByIdIn(allowed.get(), pageable);
        return PagedResponse.from(centres.map(this::toCentreResponse));
    }

    public CentreResponse getCentre(String id) {
        accessScopeService.assertCanAccessCentre(id);
        EducationCentre centre = centreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        return toCentreResponse(centre);
    }

    public CentreResponse createCentre(CentreRequest request) {
        String code = request.code().trim().toUpperCase();
        if (centreRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Education centre with code " + code + " already exists");
        }
        EducationCentre centre = new EducationCentre();
        applyCentreFields(centre, request, code);
        centre.setActive(request.active() == null || request.active());
        EducationCentre saved = centreRepository.save(centre);

        activityLogService.recordCurrentActor("CENTRE_CREATED", "EducationCentre", saved.getId(),
                "Created education centre " + saved.getName(), Map.of("code", saved.getCode()));
        return toCentreResponse(saved);
    }

    public CentreResponse updateCentre(String id, CentreRequest request) {
        EducationCentre centre = centreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        String code = request.code().trim().toUpperCase();
        if (!centre.getCode().equalsIgnoreCase(code) && centreRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Education centre with code " + code + " already exists");
        }
        applyCentreFields(centre, request, code);
        if (request.active() != null) {
            centre.setActive(request.active());
        }
        EducationCentre saved = centreRepository.save(centre);

        activityLogService.recordCurrentActor("CENTRE_UPDATED", "EducationCentre", saved.getId(),
                "Updated education centre " + saved.getName(), Map.of("code", saved.getCode()));
        return toCentreResponse(saved);
    }

    public void deleteCentre(String id) {
        EducationCentre centre = centreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        centre.setActive(false);
        centreRepository.save(centre);
        activityLogService.recordCurrentActor("CENTRE_DEACTIVATED", "EducationCentre", centre.getId(),
                "Deactivated education centre " + centre.getName(), Map.of("code", centre.getCode()));
    }

    public List<ClassResponse> listClasses(String centreId) {
        Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
        List<LearningClass> classes;
        if (centreId != null && !centreId.isBlank()) {
            accessScopeService.assertCanAccessCentre(centreId);
            classes = classRepository.findByCentreId(centreId);
        } else if (allowed.isEmpty()) {
            classes = classRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        } else {
            classes = classRepository.findByCentreIdIn(allowed.get());
        }
        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
        return classes.stream()
                .map(c -> toClassResponse(c, centreNames.getOrDefault(c.getCentreId(), "Unknown Centre")))
                .toList();
    }

    public ClassResponse createClass(ClassRequest request) {
        String code = request.code().trim().toUpperCase();
        if (classRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Class with code " + code + " already exists");
        }
        EducationCentre centre = centreRepository.findById(request.centreId())
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        LearningClass cls = new LearningClass();
        applyClassFields(cls, request, code);
        cls.setActive(request.active() == null || request.active());
        LearningClass saved = classRepository.save(cls);

        activityLogService.recordCurrentActor("CLASS_CREATED", "LearningClass", saved.getId(),
                "Created class " + saved.getName() + " in " + centre.getName(), Map.of("code", saved.getCode()));
        return toClassResponse(saved, centre.getName());
    }

    public ClassResponse updateClass(String id, ClassRequest request) {
        LearningClass cls = classRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
        String code = request.code().trim().toUpperCase();
        if (!cls.getCode().equalsIgnoreCase(code) && classRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Class with code " + code + " already exists");
        }
        EducationCentre centre = centreRepository.findById(request.centreId())
                .orElseThrow(() -> new ResourceNotFoundException("Education centre not found"));
        applyClassFields(cls, request, code);
        if (request.active() != null) {
            cls.setActive(request.active());
        }
        LearningClass saved = classRepository.save(cls);

        activityLogService.recordCurrentActor("CLASS_UPDATED", "LearningClass", saved.getId(),
                "Updated class " + saved.getName(), Map.of("code", saved.getCode()));
        return toClassResponse(saved, centre.getName());
    }

    public void deleteClass(String id) {
        LearningClass cls = classRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
        cls.setActive(false);
        classRepository.save(cls);
        activityLogService.recordCurrentActor("CLASS_DEACTIVATED", "LearningClass", cls.getId(),
                "Deactivated class " + cls.getName(), Map.of("code", cls.getCode()));
    }

    private void applyCentreFields(EducationCentre centre, CentreRequest req, String code) {
        centre.setCode(code);
        centre.setName(req.name().trim());
        centre.setDistrict(req.district().trim());
        centre.setVillageOrTown(req.villageOrTown().trim());
        centre.setState(req.state() != null && !req.state().isBlank() ? req.state().trim() : "Tamil Nadu");
        centre.setAddress(req.address() != null ? req.address().trim() : null);
        centre.setCoordinatorName(req.coordinatorName() != null ? req.coordinatorName().trim() : null);
        centre.setContactPhone(req.contactPhone() != null ? req.contactPhone().trim() : null);
        centre.setCapacity(req.capacity());
    }

    private void applyClassFields(LearningClass cls, ClassRequest req, String code) {
        cls.setCode(code);
        cls.setName(req.name().trim());
        cls.setGradeLevel(req.gradeLevel().trim());
        cls.setCentreId(req.centreId());
        cls.setSchedule(req.schedule() != null ? req.schedule().trim() : null);
        cls.setAcademicYear(req.academicYear() != null ? req.academicYear().trim() : "2026-2027");
        cls.setSubjects(req.subjects() != null ? req.subjects() : List.of());
    }

    private CentreResponse toCentreResponse(EducationCentre c) {
        long students = studentRepository.countByCentreId(c.getId());
        long classes = classRepository.findByCentreId(c.getId()).size();
        return new CentreResponse(
                c.getId(), c.getCode(), c.getName(), c.getDistrict(), c.getVillageOrTown(),
                c.getState(), c.getAddress(), c.getCoordinatorName(), c.getContactPhone(),
                c.getCapacity(), c.isActive(), students, classes, c.getCreatedAt()
        );
    }

    private ClassResponse toClassResponse(LearningClass c, String centreName) {
        return new ClassResponse(
                c.getId(), c.getCode(), c.getName(), c.getGradeLevel(),
                c.getCentreId(), centreName, c.getSchedule(), c.getAcademicYear(),
                c.getSubjects(), c.isActive(), c.getCreatedAt()
        );
    }
}
