package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.EducationCentre;

import java.util.List;
import java.util.Optional;

public interface EducationCentreRepository extends MongoRepository<EducationCentre, String> {
    Optional<EducationCentre> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<EducationCentre> findByIdIn(List<String> ids);
    Page<EducationCentre> findByIdIn(List<String> ids, Pageable pageable);
    long countByActiveTrue();
}
