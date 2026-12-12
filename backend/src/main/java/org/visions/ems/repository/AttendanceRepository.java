package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.Attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends MongoRepository<Attendance, String> {
    Optional<Attendance> findByStudentIdAndDate(String studentId, LocalDate date);
    boolean existsByStudentIdAndDate(String studentId, LocalDate date);
    List<Attendance> findByStudentIdOrderByDateDesc(String studentId);
    Page<Attendance> findByStudentIdOrderByDateDesc(String studentId, Pageable pageable);
    List<Attendance> findByClassIdAndDate(String classId, LocalDate date);
    List<Attendance> findByDateBetween(LocalDate start, LocalDate end);
    List<Attendance> findByCentreIdInAndDateBetween(List<String> centreIds, LocalDate start, LocalDate end);
    List<Attendance> findByStudentIdAndDateBetweenOrderByDateDesc(String studentId, LocalDate start, LocalDate end);
}
