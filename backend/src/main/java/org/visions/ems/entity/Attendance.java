package org.visions.ems.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "attendance")
@CompoundIndexes({
        @CompoundIndex(name = "uniq_student_date", def = "{'studentId': 1, 'date': 1}", unique = true),
        @CompoundIndex(name = "idx_centre_date", def = "{'centreId': 1, 'date': 1}"),
        @CompoundIndex(name = "idx_class_date", def = "{'classId': 1, 'date': 1}")
})
public class Attendance {
    @Id
    private String id;

    @Indexed
    private String studentId;

    @Indexed
    private String centreId;

    @Indexed
    private String classId;

    @Indexed
    private LocalDate date;

    private AttendanceStatus status;
    private String markedByUserId;
    private String remarks;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getCentreId() { return centreId; }
    public void setCentreId(String centreId) { this.centreId = centreId; }

    public String getClassId() { return classId; }
    public void setClassId(String classId) { this.classId = classId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceStatus status) { this.status = status; }

    public String getMarkedByUserId() { return markedByUserId; }
    public void setMarkedByUserId(String markedByUserId) { this.markedByUserId = markedByUserId; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
