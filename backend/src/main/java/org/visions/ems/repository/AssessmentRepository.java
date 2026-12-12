package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.Assessment;

import java.util.List;

public interface AssessmentRepository extends MongoRepository<Assessment, String> {
    Page<Assessment> findByCentreIdIn(List<String> centreIds, Pageable pageable);
    List<Assessment> findByClassId(String classId);
}
