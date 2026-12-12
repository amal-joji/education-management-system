package org.visions.ems.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "volunteers")
public class Volunteer {
    @Id
    private String id;

    @Indexed(unique = true)
    private String volunteerCode;

    @Indexed(unique = true)
    private String userId;

    private String fullName;
    private String email;
    private String phone;

    @Indexed
    private List<String> assignedCentreIds = new ArrayList<>();

    private List<String> assignedClassIds = new ArrayList<>();
    private List<String> subjects = new ArrayList<>();
    private String qualification;
    private LocalDate joinedDate;

    @Indexed
    private VolunteerStatus status = VolunteerStatus.ACTIVE;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getVolunteerCode() { return volunteerCode; }
    public void setVolunteerCode(String volunteerCode) { this.volunteerCode = volunteerCode; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public List<String> getAssignedCentreIds() { return assignedCentreIds; }
    public void setAssignedCentreIds(List<String> assignedCentreIds) { this.assignedCentreIds = assignedCentreIds; }

    public List<String> getAssignedClassIds() { return assignedClassIds; }
    public void setAssignedClassIds(List<String> assignedClassIds) { this.assignedClassIds = assignedClassIds; }

    public List<String> getSubjects() { return subjects; }
    public void setSubjects(List<String> subjects) { this.subjects = subjects; }

    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }

    public LocalDate getJoinedDate() { return joinedDate; }
    public void setJoinedDate(LocalDate joinedDate) { this.joinedDate = joinedDate; }

    public VolunteerStatus getStatus() { return status; }
    public void setStatus(VolunteerStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
