package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.EnrollmentStatus;
import org.visions.ems.entity.Student;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends MongoRepository<Student, String> {
    Optional<Student> findByStudentCodeIgnoreCase(String studentCode);
    Optional<Student> findByUserId(String userId);
    boolean existsByStudentCodeIgnoreCase(String studentCode);
    long countByCentreId(String centreId);
    long countByEnrollmentStatus(EnrollmentStatus status);
    List<Student> findByCentreId(String centreId);
    List<Student> findByClassId(String classId);
    Page<Student> findByCentreIdIn(List<String> centreIds, Pageable pageable);
}
