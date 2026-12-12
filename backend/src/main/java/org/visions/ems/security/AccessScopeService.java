package org.visions.ems.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.visions.ems.entity.Role;
import org.visions.ems.entity.Student;
import org.visions.ems.entity.Volunteer;
import org.visions.ems.exception.ForbiddenOperationException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.repository.VolunteerRepository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class AccessScopeService {

    private final VolunteerRepository volunteerRepository;
    private final StudentRepository studentRepository;

    public AccessScopeService(VolunteerRepository volunteerRepository, StudentRepository studentRepository) {
        this.volunteerRepository = volunteerRepository;
        this.studentRepository = studentRepository;
    }

    public UserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new ForbiddenOperationException("Authentication required");
        }
        return principal;
    }

    public boolean isAdmin() {
        return currentPrincipal().getRole() == Role.ADMIN;
    }

    public boolean isVolunteer() {
        return currentPrincipal().getRole() == Role.VOLUNTEER;
    }

    public boolean isStudent() {
        return currentPrincipal().getRole() == Role.STUDENT;
    }

    /**
     * Returns Optional.empty() for ADMIN (unrestricted), or the scoped list of centre IDs for VOLUNTEER/STUDENT.
     */
    public Optional<List<String>> getAllowedCentreIds() {
        UserPrincipal principal = currentPrincipal();
        if (principal.getRole() == Role.ADMIN) {
            return Optional.empty();
        }
        if (principal.getRole() == Role.VOLUNTEER) {
            Volunteer volunteer = volunteerRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found for current user"));
            return Optional.of(volunteer.getAssignedCentreIds() != null
                    ? volunteer.getAssignedCentreIds()
                    : Collections.emptyList());
        }
        Student student = getCurrentStudentProfile();
        return Optional.of(student.getCentreId() != null ? List.of(student.getCentreId()) : Collections.emptyList());
    }

    public Volunteer getCurrentVolunteerProfile() {
        UserPrincipal principal = currentPrincipal();
        return volunteerRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found"));
    }

    public Student getCurrentStudentProfile() {
        UserPrincipal principal = currentPrincipal();
        return studentRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    public void assertCanAccessCentre(String centreId) {
        if (isAdmin()) {
            return;
        }
        List<String> allowed = getAllowedCentreIds().orElse(Collections.emptyList());
        if (centreId == null || !allowed.contains(centreId)) {
            throw new ForbiddenOperationException("You do not have permission to access this education centre.");
        }
    }

    public void assertCanReadStudent(Student student) {
        UserPrincipal principal = currentPrincipal();
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.STUDENT) {
            if (!principal.getId().equals(student.getUserId()) && !student.getId().equals(principal.getProfileId())) {
                throw new ForbiddenOperationException("Students can only access their own records.");
            }
            return;
        }
        assertCanAccessCentre(student.getCentreId());
    }

    public void assertCanManageStudentAcademicRecords(Student student) {
        UserPrincipal principal = currentPrincipal();
        if (principal.getRole() == Role.STUDENT) {
            throw new ForbiddenOperationException("Students cannot modify attendance or academic records.");
        }
        assertCanAccessCentre(student.getCentreId());
    }
}
