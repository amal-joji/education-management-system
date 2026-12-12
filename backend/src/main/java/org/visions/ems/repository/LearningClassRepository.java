package org.visions.ems.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.LearningClass;

import java.util.List;
import java.util.Optional;

public interface LearningClassRepository extends MongoRepository<LearningClass, String> {
    Optional<LearningClass> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<LearningClass> findByCentreId(String centreId);
    List<LearningClass> findByCentreIdIn(List<String> centreIds);
}
