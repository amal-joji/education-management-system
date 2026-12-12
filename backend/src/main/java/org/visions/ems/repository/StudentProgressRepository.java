package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.StudentProgress;

import java.util.List;
import java.util.Optional;

public interface StudentProgressRepository extends MongoRepository<StudentProgress, String> {
    Page<StudentProgress> findByStudentIdOrderByRecordedDateDesc(String studentId, Pageable pageable);
    List<StudentProgress> findByStudentIdOrderByRecordedDateAsc(String studentId);
    Optional<StudentProgress> findByStudentIdAndAssessmentId(String studentId, String assessmentId);
}
