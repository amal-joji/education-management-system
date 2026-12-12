package org.visions.ems.dto;

import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record OverviewMetrics(
            long totalStudents,
            long activeStudents,
            long activeVolunteers,
            long educationCentres,
            double todayAttendancePercentage,
            double monthlyAttendancePercentage,
            double averageAcademicPercentage
    ) {}

    public record AttendanceTrendPoint(
            String period,
            long present,
            long late,
            long absent,
            long total,
            double attendancePercentage
    ) {}

    public record CentreAttendanceStat(
            String centreId,
            String centreName,
            String district,
            long studentCount,
            long totalMarked,
            long presentOrLate,
            double attendancePercentage
    ) {}

    public record SubjectPerformanceStat(
            String subject,
            long recordCount,
            double averagePercentage,
            long needsSupportCount,
            long proficientOrAdvancedCount
    ) {}

    public record EnrollmentTrendPoint(
            String month,
            long enrolledCount
    ) {}

    public record DashboardPayload(
            OverviewMetrics overview,
            List<AttendanceTrendPoint> attendanceTrends,
            List<CentreAttendanceStat> centreAttendance,
            List<SubjectPerformanceStat> subjectPerformance,
            List<EnrollmentTrendPoint> enrollmentTrends
    ) {}
}
