package org.visions.ems.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.visions.ems.dto.AttendanceDtos.AttendanceRequest;
import org.visions.ems.dto.AttendanceDtos.MonthlyAttendanceSummary;
import org.visions.ems.entity.Attendance;
import org.visions.ems.entity.AttendanceStatus;
import org.visions.ems.entity.Role;
import org.visions.ems.entity.Student;
import org.visions.ems.entity.User;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ForbiddenOperationException;
import org.visions.ems.repository.AttendanceRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.security.UserPrincipal;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock private AttendanceRepository attendanceRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private StudentService studentService;
    @Mock private MongoTemplate mongoTemplate;
    @Mock private AccessScopeService accessScopeService;
    @Mock private ActivityLogService activityLogService;

    @InjectMocks
    private AttendanceService attendanceService;

    @Test
    void markSingle_rejectsDuplicateStudentAndDate() {
        Student student = new Student();
        student.setId("st-1");
        student.setStudentCode("VGE-2026-0001");
        student.setCentreId("c-1");

        LocalDate today = LocalDate.now();
        when(studentRepository.findById("st-1")).thenReturn(Optional.of(student));
        when(attendanceRepository.existsByStudentIdAndDate("st-1", today)).thenReturn(true);

        AttendanceRequest req = new AttendanceRequest("st-1", today, AttendanceStatus.PRESENT, null);
        assertThatThrownBy(() -> attendanceService.markSingle(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already recorded");
    }

    @Test
    void markSingle_rejectsUnauthorizedCentreVolunteer() {
        Student student = new Student();
        student.setId("st-2");
        student.setCentreId("c-unassigned");

        when(studentRepository.findById("st-2")).thenReturn(Optional.of(student));
        doThrow(new ForbiddenOperationException("Forbidden")).when(accessScopeService)
                .assertCanManageStudentAcademicRecords(student);

        AttendanceRequest req = new AttendanceRequest("st-2", LocalDate.now(), AttendanceStatus.PRESENT, null);
        assertThatThrownBy(() -> attendanceService.markSingle(req))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void markSingle_savesWhenValid() {
        Student student = new Student();
        student.setId("st-1");
        student.setStudentCode("VGE-2026-0001");
        student.setFullName("Divya S");
        student.setCentreId("c-1");
        student.setClassId("cls-1");

        User u = new User();
        u.setId("u-1");
        u.setEmail("admin@visions-ems.org");
        u.setRole(Role.ADMIN);
        u.setActive(true);

        LocalDate today = LocalDate.now();
        when(studentRepository.findById("st-1")).thenReturn(Optional.of(student));
        when(attendanceRepository.existsByStudentIdAndDate("st-1", today)).thenReturn(false);
        when(accessScopeService.currentPrincipal()).thenReturn(new UserPrincipal(u));
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> {
            Attendance a = inv.getArgument(0);
            a.setId("att-1");
            return a;
        });
        when(studentService.centreNameMap()).thenReturn(Map.of("c-1", "Hub 1"));
        when(studentService.classNameMap()).thenReturn(Map.of("cls-1", "Batch A"));

        var res = attendanceService.markSingle(new AttendanceRequest("st-1", today, AttendanceStatus.LATE, "Rain delay"));
        assertThat(res.id()).isEqualTo("att-1");
        assertThat(res.status()).isEqualTo(AttendanceStatus.LATE);
        verify(activityLogService).recordCurrentActor(eq("ATTENDANCE_MARKED"), eq("Attendance"), eq("att-1"), any(), any());
    }

    @Test
    void getMonthlySummary_calculatesPercentageIncludingPresentAndLate() {
        Student st = new Student();
        st.setId("st-1");
        when(accessScopeService.isStudent()).thenReturn(true);
        when(accessScopeService.getCurrentStudentProfile()).thenReturn(st);

        Attendance a1 = new Attendance(); a1.setStatus(AttendanceStatus.PRESENT);
        Attendance a2 = new Attendance(); a2.setStatus(AttendanceStatus.LATE);
        Attendance a3 = new Attendance(); a3.setStatus(AttendanceStatus.ABSENT);
        Attendance a4 = new Attendance(); a4.setStatus(AttendanceStatus.PRESENT);

        when(attendanceRepository.findByStudentIdAndDateBetweenOrderByDateDesc(eq("st-1"), any(), any()))
                .thenReturn(List.of(a1, a2, a3, a4));

        MonthlyAttendanceSummary summary = attendanceService.getMonthlySummary(2026, 12, null, null);
        assertThat(summary.totalRecords()).isEqualTo(4);
        assertThat(summary.presentCount()).isEqualTo(2);
        assertThat(summary.lateCount()).isEqualTo(1);
        assertThat(summary.absentCount()).isEqualTo(1);
        assertThat(summary.attendancePercentage()).isEqualTo(75.0);
    }
}
