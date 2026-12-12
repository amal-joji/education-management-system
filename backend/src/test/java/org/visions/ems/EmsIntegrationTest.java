package org.visions.ems;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.visions.ems.entity.Role;
import org.visions.ems.entity.User;
import org.visions.ems.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDb() {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(name);
        }
        User admin = new User();
        admin.setEmail("admin@test.org");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123"));
        admin.setFullName("Test Admin");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
    }

    private JsonNode login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void authenticationAndRoleBasedAccessAndEndToEndWorkflow() throws Exception {
        // 1. Invalid credentials rejected
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "admin@test.org", "password", "wrong"))))
                .andExpect(status().isUnauthorized());

        // 2. Unauthenticated request rejected
        mockMvc.perform(get("/api/v1/students"))
                .andExpect(status().isUnauthorized());

        // 3. Admin login + refresh token rotation
        JsonNode adminAuth = login("admin@test.org", "AdminPass123");
        String adminToken = adminAuth.get("accessToken").asText();
        String refreshToken = adminAuth.get("refreshToken").asText();
        assertThat(adminToken).isNotBlank();

        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode refreshed = objectMapper.readTree(refreshRes.getResponse().getContentAsString());
        adminToken = refreshed.get("accessToken").asText();

        // 4. Create 2 centres & 2 classes
        MvcResult c1Res = mockMvc.perform(post("/api/v1/centres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "TST-01", "name", "Hub One", "district", "Vellore",
                                "villageOrTown", "Katpadi", "capacity", 40))))
                .andExpect(status().isCreated())
                .andReturn();
        String c1Id = objectMapper.readTree(c1Res.getResponse().getContentAsString()).get("id").asText();

        MvcResult c2Res = mockMvc.perform(post("/api/v1/centres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "TST-02", "name", "Hub Two", "district", "Cuddalore",
                                "villageOrTown", "Panruti", "capacity", 30))))
                .andExpect(status().isCreated())
                .andReturn();
        String c2Id = objectMapper.readTree(c2Res.getResponse().getContentAsString()).get("id").asText();

        MvcResult cls1Res = mockMvc.perform(post("/api/v1/classes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "CLS-01", "name", "Grade 7", "gradeLevel", "Grade 7", "centreId", c1Id))))
                .andExpect(status().isCreated())
                .andReturn();
        String cls1Id = objectMapper.readTree(cls1Res.getResponse().getContentAsString()).get("id").asText();

        MvcResult cls2Res = mockMvc.perform(post("/api/v1/classes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "CLS-02", "name", "Grade 8", "gradeLevel", "Grade 8", "centreId", c2Id))))
                .andExpect(status().isCreated())
                .andReturn();
        String cls2Id = objectMapper.readTree(cls2Res.getResponse().getContentAsString()).get("id").asText();

        // 5. Register volunteer assigned ONLY to c1Id
        mockMvc.perform(post("/api/v1/volunteers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Vol One",
                                "email", "vol1@test.org",
                                "password", "VolPass123",
                                "assignedCentreIds", List.of(c1Id),
                                "subjects", List.of("Mathematics")))))
                .andExpect(status().isCreated());

        // 6. Register student in c1Id (with student portal login) and student in c2Id
        MvcResult s1Res = mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student One",
                                "centreId", c1Id,
                                "classId", cls1Id,
                                "guardianPhone", "+91 98765 43210",
                                "loginEmail", "stu1@test.org",
                                "loginPassword", "StuPass123"))))
                .andExpect(status().isCreated())
                .andReturn();
        String s1Id = objectMapper.readTree(s1Res.getResponse().getContentAsString()).get("id").asText();

        MvcResult s2Res = mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student Two",
                                "centreId", c2Id,
                                "classId", cls2Id))))
                .andExpect(status().isCreated())
                .andReturn();
        String s2Id = objectMapper.readTree(s2Res.getResponse().getContentAsString()).get("id").asText();

        // 7. Volunteer login & scope enforcement
        String volToken = login("vol1@test.org", "VolPass123").get("accessToken").asText();

        // Volunteer can access s1 (in assigned centre c1Id) with masked guardian phone
        mockMvc.perform(get("/api/v1/students/" + s1Id).header("Authorization", "Bearer " + volToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardianPhone").value("******3210"));

        // Volunteer CANNOT access s2 (in unassigned centre c2Id)
        mockMvc.perform(get("/api/v1/students/" + s2Id).header("Authorization", "Bearer " + volToken))
                .andExpect(status().isForbidden());

        // Volunteer CANNOT create centres
        mockMvc.perform(post("/api/v1/centres")
                        .header("Authorization", "Bearer " + volToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "BAD-01", "name", "Nope", "district", "X", "villageOrTown", "Y", "capacity", 10))))
                .andExpect(status().isForbidden());

        // 8. Volunteer marks attendance for s1; duplicate rejected with 409 Conflict
        String today = LocalDate.now().toString();
        mockMvc.perform(post("/api/v1/attendance")
                        .header("Authorization", "Bearer " + volToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", s1Id, "date", today, "status", "PRESENT"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/attendance")
                        .header("Authorization", "Bearer " + volToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", s1Id, "date", today, "status", "ABSENT"))))
                .andExpect(status().isConflict());

        // 9. Volunteer records progress
        mockMvc.perform(post("/api/v1/progress")
                        .header("Authorization", "Bearer " + volToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", s1Id,
                                "subject", "Mathematics",
                                "assessmentTitle", "Quiz 1",
                                "score", 42,
                                "maxScore", 50,
                                "observation", "Strong algebra skills"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.percentage").value(84.0));

        // 10. Student login & strict RBAC
        String stuToken = login("stu1@test.org", "StuPass123").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/students/me").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Student One"));

        // Student cannot list all students or export reports or mark attendance
        mockMvc.perform(get("/api/v1/students").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/export/students").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden());

        // 11. Admin analytics & CSV export check
        mockMvc.perform(get("/api/v1/analytics/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview.totalStudents").value(2));

        MvcResult csvRes = mockMvc.perform(get("/api/v1/reports/export/attendance")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("Student One");
    }
}
