package org.visions.ems.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.visions.ems.dto.StudentDtos.CreateStudentRequest;
import org.visions.ems.entity.EducationCentre;
import org.visions.ems.entity.EnrollmentStatus;
import org.visions.ems.entity.LearningClass;
import org.visions.ems.entity.Student;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.repository.EducationCentreRepository;
import org.visions.ems.repository.LearningClassRepository;
import org.visions.ems.repository.StudentRepository;
import org.visions.ems.repository.UserRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.util.CodeGenerator;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private EducationCentreRepository centreRepository;
    @Mock private LearningClassRepository classRepository;
    @Mock private UserRepository userRepository;
    @Mock private MongoTemplate mongoTemplate;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private CodeGenerator codeGenerator;
    @Mock private AccessScopeService accessScopeService;
    @Mock private ActivityLogService activityLogService;

    @InjectMocks
    private StudentService studentService;

    @Test
    void createStudent_rejectsClassFromDifferentCentre() {
        EducationCentre centre = new EducationCentre();
        centre.setId("centre-1");
        LearningClass cls = new LearningClass();
        cls.setId("cls-2");
        cls.setCentreId("centre-99");

        when(centreRepository.findById("centre-1")).thenReturn(Optional.of(centre));
        when(classRepository.findById("cls-2")).thenReturn(Optional.of(cls));

        CreateStudentRequest req = new CreateStudentRequest(
                "Ananya R", null, "Female", "centre-1", "cls-2",
                null, null, null, null, null, EnrollmentStatus.ACTIVE, null, null, null
        );

        assertThatThrownBy(() -> studentService.createStudent(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void getStudent_masksGuardianPhoneForVolunteers() {
        Student student = new Student();
        student.setId("st-10");
        student.setStudentCode("VGE-2026-0010");
        student.setFullName("Karthik R");
        student.setCentreId("c-1");
        student.setClassId("cls-1");
        student.setGuardianPhone("+91 98765 43210");

        when(studentRepository.findById("st-10")).thenReturn(Optional.of(student));
        when(accessScopeService.isAdmin()).thenReturn(false);
        when(accessScopeService.isStudent()).thenReturn(false);

        var res = studentService.getStudent("st-10");
        assertThat(res.guardianPhone()).isEqualTo("******3210");
    }
}
