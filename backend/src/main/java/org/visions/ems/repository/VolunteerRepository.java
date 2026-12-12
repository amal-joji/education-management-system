package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.Volunteer;
import org.visions.ems.entity.VolunteerStatus;

import java.util.Optional;

public interface VolunteerRepository extends MongoRepository<Volunteer, String> {
    Optional<Volunteer> findByUserId(String userId);
    Optional<Volunteer> findByVolunteerCodeIgnoreCase(String volunteerCode);
    boolean existsByVolunteerCodeIgnoreCase(String volunteerCode);
    long countByStatus(VolunteerStatus status);
    Page<Volunteer> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String name, String email, Pageable pageable);
}
