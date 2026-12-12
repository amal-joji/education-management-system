package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.dto.VolunteerDtos.*;
import org.visions.ems.entity.*;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ForbiddenOperationException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.EducationCentreRepository;
import org.visions.ems.repository.UserRepository;
import org.visions.ems.repository.VolunteerRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.util.CodeGenerator;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class VolunteerService {

    private final VolunteerRepository volunteerRepository;
    private final UserRepository userRepository;
    private final EducationCentreRepository centreRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodeGenerator codeGenerator;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public VolunteerService(
            VolunteerRepository volunteerRepository,
            UserRepository userRepository,
            EducationCentreRepository centreRepository,
            PasswordEncoder passwordEncoder,
            CodeGenerator codeGenerator,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.volunteerRepository = volunteerRepository;
        this.userRepository = userRepository;
        this.centreRepository = centreRepository;
        this.passwordEncoder = passwordEncoder;
        this.codeGenerator = codeGenerator;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    public PagedResponse<VolunteerResponse> listVolunteers(String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Volunteer> volunteers = (q != null && !q.isBlank())
                ? volunteerRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(q.trim(), q.trim(), pageable)
                : volunteerRepository.findAll(pageable);

        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));

        return PagedResponse.from(volunteers.map(v -> toResponse(v, centreNames)));
    }

    public VolunteerResponse getMyProfile() {
        Volunteer volunteer = accessScopeService.getCurrentVolunteerProfile();
        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
        return toResponse(volunteer, centreNames);
    }

    public VolunteerResponse getVolunteer(String id) {
        Volunteer volunteer = volunteerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer not found"));
        if (!accessScopeService.isAdmin()) {
            String currentUserId = accessScopeService.currentPrincipal().getId();
            if (!currentUserId.equals(volunteer.getUserId())) {
                throw new ForbiddenOperationException("Cannot view another volunteer's profile");
            }
        }
        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
        return toResponse(volunteer, centreNames);
    }

    public VolunteerResponse createVolunteer(CreateVolunteerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with email " + email + " already exists");
        }
        List<String> centreIds = request.assignedCentreIds() != null ? request.assignedCentreIds() : List.of();
        validateCentresExist(centreIds);

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        user.setRole(Role.VOLUNTEER);
        user.setActive(true);
        User savedUser = userRepository.save(user);

        Volunteer volunteer = new Volunteer();
        volunteer.setVolunteerCode(codeGenerator.nextVolunteerCode());
        volunteer.setUserId(savedUser.getId());
        volunteer.setFullName(savedUser.getFullName());
        volunteer.setEmail(email);
        volunteer.setPhone(savedUser.getPhone());
        volunteer.setAssignedCentreIds(centreIds);
        volunteer.setAssignedClassIds(request.assignedClassIds() != null ? request.assignedClassIds() : List.of());
        volunteer.setSubjects(request.subjects() != null ? request.subjects() : List.of());
        volunteer.setQualification(request.qualification() != null ? request.qualification().trim() : null);
        volunteer.setJoinedDate(request.joinedDate() != null ? request.joinedDate() : LocalDate.now());
        volunteer.setStatus(VolunteerStatus.ACTIVE);

        Volunteer savedVolunteer = volunteerRepository.save(volunteer);
        savedUser.setProfileId(savedVolunteer.getId());
        userRepository.save(savedUser);

        notificationService.notifyUser(savedUser.getId(),
                "Welcome to Visions EMS",
                "You have been assigned to " + centreIds.size() + " learning centre(s).",
                NotificationType.INFO);

        activityLogService.recordCurrentActor("VOLUNTEER_CREATED", "Volunteer", savedVolunteer.getId(),
                "Registered volunteer " + savedVolunteer.getVolunteerCode(),
                Map.of("centreCount", centreIds.size()));

        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
        return toResponse(savedVolunteer, centreNames);
    }

    public VolunteerResponse updateVolunteer(String id, UpdateVolunteerRequest request) {
        Volunteer volunteer = volunteerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer not found"));
        List<String> centreIds = request.assignedCentreIds() != null ? request.assignedCentreIds() : List.of();
        validateCentresExist(centreIds);

        volunteer.setFullName(request.fullName().trim());
        volunteer.setPhone(request.phone() != null ? request.phone().trim() : null);
        volunteer.setAssignedCentreIds(centreIds);
        volunteer.setAssignedClassIds(request.assignedClassIds() != null ? request.assignedClassIds() : List.of());
        volunteer.setSubjects(request.subjects() != null ? request.subjects() : List.of());
        volunteer.setQualification(request.qualification() != null ? request.qualification().trim() : null);
        if (request.status() != null) {
            volunteer.setStatus(request.status());
        }
        Volunteer saved = volunteerRepository.save(volunteer);

        userRepository.findById(volunteer.getUserId()).ifPresent(u -> {
            u.setFullName(saved.getFullName());
            u.setPhone(saved.getPhone());
            u.setActive(saved.getStatus() == VolunteerStatus.ACTIVE);
            userRepository.save(u);
        });

        activityLogService.recordCurrentActor("VOLUNTEER_UPDATED", "Volunteer", saved.getId(),
                "Updated volunteer assignments for " + saved.getVolunteerCode(),
                Map.of("centreCount", centreIds.size(), "status", saved.getStatus().name()));

        Map<String, String> centreNames = centreRepository.findAll().stream()
                .collect(Collectors.toMap(EducationCentre::getId, EducationCentre::getName, (a, b) -> a));
        return toResponse(saved, centreNames);
    }

    private void validateCentresExist(List<String> centreIds) {
        if (centreIds.isEmpty()) {
            return;
        }
        List<EducationCentre> found = centreRepository.findByIdIn(centreIds);
        if (found.size() != centreIds.stream().distinct().count()) {
            throw new BadRequestException("One or more assigned education centres do not exist");
        }
    }

    private VolunteerResponse toResponse(Volunteer v, Map<String, String> centreNames) {
        List<String> names = v.getAssignedCentreIds() == null ? List.of() : v.getAssignedCentreIds().stream()
                .map(cid -> centreNames.getOrDefault(cid, "Unknown"))
                .toList();
        return new VolunteerResponse(
                v.getId(), v.getVolunteerCode(), v.getUserId(), v.getFullName(),
                v.getEmail(), v.getPhone(), v.getAssignedCentreIds(), names,
                v.getAssignedClassIds(), v.getSubjects(), v.getQualification(),
                v.getJoinedDate(), v.getStatus(), v.getCreatedAt()
        );
    }
}
