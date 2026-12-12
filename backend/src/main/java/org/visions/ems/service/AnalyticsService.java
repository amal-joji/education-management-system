package org.visions.ems.service;

import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.AnalyticsDtos.*;
import org.visions.ems.entity.*;
import org.visions.ems.repository.EducationCentreRepository;
import org.visions.ems.repository.VolunteerRepository;
import org.visions.ems.security.AccessScopeService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final MongoTemplate mongoTemplate;
    private final EducationCentreRepository centreRepository;
    private final VolunteerRepository volunteerRepository;
    private final AccessScopeService accessScopeService;

    public AnalyticsService(
            MongoTemplate mongoTemplate,
            EducationCentreRepository centreRepository,
            VolunteerRepository volunteerRepository,
            AccessScopeService accessScopeService
    ) {
        this.mongoTemplate = mongoTemplate;
        this.centreRepository = centreRepository;
        this.volunteerRepository = volunteerRepository;
        this.accessScopeService = accessScopeService;
    }

    public DashboardPayload getDashboardPayload(String centreIdFilter, int days) {
        int safeDays = Math.min(180, Math.max(7, days));
        OverviewMetrics overview = getOverview(centreIdFilter);
        List<AttendanceTrendPoint> trends = getAttendanceTrends(centreIdFilter, safeDays);
        List<CentreAttendanceStat> centreAttendance = getCentreAttendance(centreIdFilter);
        List<SubjectPerformanceStat> subjectPerformance = getSubjectPerformance(centreIdFilter);
        List<EnrollmentTrendPoint> enrollmentTrends = getEnrollmentTrends(centreIdFilter);
        return new DashboardPayload(overview, trends, centreAttendance, subjectPerformance, enrollmentTrends);
    }

    public OverviewMetrics getOverview(String centreIdFilter) {
        Criteria studentScope = buildScopeCriteria(centreIdFilter, true);
        long totalStudents = mongoTemplate.count(new Query(studentScope), Student.class);

        Criteria activeStudentScope = new Criteria().andOperator(
                studentScope,
                Criteria.where("enrollmentStatus").is(EnrollmentStatus.ACTIVE)
        );
        long activeStudents = mongoTemplate.count(new Query(activeStudentScope), Student.class);

        long activeVolunteers;
        long centreCount;
        if (accessScopeService.isAdmin()) {
            activeVolunteers = volunteerRepository.countByStatus(VolunteerStatus.ACTIVE);
            centreCount = centreRepository.countByActiveTrue();
        } else {
            List<String> allowed = accessScopeService.getAllowedCentreIds().orElse(List.of());
            centreCount = allowed.size();
            activeVolunteers = volunteerRepository.countByStatus(VolunteerStatus.ACTIVE);
        }

        LocalDate today = LocalDate.now();
        double todayAttendancePct = computeAttendancePercentageForRange(centreIdFilter, today, today);

        YearMonth currentMonth = YearMonth.now();
        double monthlyAttendancePct = computeAttendancePercentageForRange(
                centreIdFilter, currentMonth.atDay(1), currentMonth.atEndOfMonth());

        double avgAcademicPct = computeAverageAcademicPercentage(centreIdFilter);

        return new OverviewMetrics(
                totalStudents,
                activeStudents,
                activeVolunteers,
                centreCount,
                todayAttendancePct,
                monthlyAttendancePct,
                avgAcademicPct
        );
    }

    public List<AttendanceTrendPoint> getAttendanceTrends(String centreIdFilter, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        Criteria matchCriteria = new Criteria().andOperator(
                buildScopeCriteria(centreIdFilter, true),
                Criteria.where("date").gte(start).lte(end)
        );

        List<AggregationOperation> ops = List.of(
                Aggregation.match(matchCriteria),
                Aggregation.group("date")
                        .count().as("total")
                        .sum(ConditionalOperators.when(Criteria.where("status").is(AttendanceStatus.PRESENT.name())).then(1).otherwise(0)).as("present")
                        .sum(ConditionalOperators.when(Criteria.where("status").is(AttendanceStatus.LATE.name())).then(1).otherwise(0)).as("late")
                        .sum(ConditionalOperators.when(Criteria.where("status").is(AttendanceStatus.ABSENT.name())).then(1).otherwise(0)).as("absent"),
                Aggregation.sort(Sort.Direction.ASC, "_id")
        );

        List<Document> docs = mongoTemplate.aggregate(Aggregation.newAggregation(ops), "attendance", Document.class)
                .getMappedResults();

        return docs.stream().map(doc -> {
            String period = String.valueOf(doc.get("_id"));
            if (doc.get("_id") instanceof Date d) {
                period = d.toInstant().toString().substring(0, 10);
            }
            long total = toLong(doc.get("total"));
            long present = toLong(doc.get("present"));
            long late = toLong(doc.get("late"));
            long absent = toLong(doc.get("absent"));
            double pct = total == 0 ? 0.0 : roundOneDecimal(((present + late) * 100.0) / total);
            return new AttendanceTrendPoint(period, present, late, absent, total, pct);
        }).toList();
    }

    public List<CentreAttendanceStat> getCentreAttendance(String centreIdFilter) {
        Criteria scope = buildScopeCriteria(centreIdFilter, true);
        LocalDate start = LocalDate.now().minusDays(30);
        Criteria matchCriteria = new Criteria().andOperator(scope, Criteria.where("date").gte(start));

        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(matchCriteria),
                Aggregation.group("centreId")
                        .count().as("totalMarked")
                        .sum(ConditionalOperators.when(
                                Criteria.where("status").in(AttendanceStatus.PRESENT.name(), AttendanceStatus.LATE.name())
                        ).then(1).otherwise(0)).as("presentOrLate")
        );

        List<Document> docs = mongoTemplate.aggregate(agg, "attendance", Document.class).getMappedResults();
        Map<String, Document> byCentre = docs.stream()
                .collect(Collectors.toMap(d -> String.valueOf(d.get("_id")), d -> d, (a, b) -> a));

        List<EducationCentre> centres;
        Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
        if (centreIdFilter != null && !centreIdFilter.isBlank()) {
            accessScopeService.assertCanAccessCentre(centreIdFilter);
            centres = centreRepository.findById(centreIdFilter).map(List::of).orElse(List.of());
        } else if (allowed.isPresent()) {
            centres = centreRepository.findByIdIn(allowed.get());
        } else {
            centres = centreRepository.findAll();
        }

        Aggregation studentCountAgg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("enrollmentStatus").is(EnrollmentStatus.ACTIVE.name())),
                Aggregation.group("centreId").count().as("count")
        );
        Map<String, Long> studentCounts = mongoTemplate.aggregate(studentCountAgg, "students", Document.class)
                .getMappedResults().stream()
                .collect(Collectors.toMap(d -> String.valueOf(d.get("_id")), d -> toLong(d.get("count")), (a, b) -> a));

        return centres.stream().map(c -> {
            Document d = byCentre.get(c.getId());
            long totalMarked = d != null ? toLong(d.get("totalMarked")) : 0L;
            long presentOrLate = d != null ? toLong(d.get("presentOrLate")) : 0L;
            double pct = totalMarked == 0 ? 0.0 : roundOneDecimal((presentOrLate * 100.0) / totalMarked);
            long studentCount = studentCounts.getOrDefault(c.getId(), 0L);
            return new CentreAttendanceStat(c.getId(), c.getName(), c.getDistrict(), studentCount, totalMarked, presentOrLate, pct);
        }).toList();
    }

    public List<SubjectPerformanceStat> getSubjectPerformance(String centreIdFilter) {
        Criteria scope = buildScopeCriteria(centreIdFilter, true);
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(scope),
                Aggregation.group("subject")
                        .count().as("recordCount")
                        .avg("percentage").as("avgPercentage")
                        .sum(ConditionalOperators.when(Criteria.where("proficiencyLevel").is(ProficiencyLevel.NEEDS_SUPPORT.name())).then(1).otherwise(0)).as("needsSupportCount")
                        .sum(ConditionalOperators.when(Criteria.where("proficiencyLevel").in(
                                ProficiencyLevel.PROFICIENT.name(), ProficiencyLevel.ADVANCED.name())).then(1).otherwise(0)).as("proficientOrAdvancedCount"),
                Aggregation.sort(Sort.Direction.DESC, "avgPercentage")
        );

        return mongoTemplate.aggregate(agg, "student_progress", Document.class).getMappedResults().stream()
                .map(d -> new SubjectPerformanceStat(
                        String.valueOf(d.get("_id")),
                        toLong(d.get("recordCount")),
                        roundOneDecimal(toDouble(d.get("avgPercentage"))),
                        toLong(d.get("needsSupportCount")),
                        toLong(d.get("proficientOrAdvancedCount"))
                ))
                .toList();
    }

    public List<EnrollmentTrendPoint> getEnrollmentTrends(String centreIdFilter) {
        Criteria scope = buildScopeCriteria(centreIdFilter, true);
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(new Criteria().andOperator(scope, Criteria.where("enrollmentDate").ne(null))),
                Aggregation.project()
                        .andExpression("dateToString('%Y-%m', enrollmentDate)").as("month"),
                Aggregation.group("month").count().as("enrolledCount"),
                Aggregation.sort(Sort.Direction.ASC, "_id")
        );

        return mongoTemplate.aggregate(agg, "students", Document.class).getMappedResults().stream()
                .map(d -> new EnrollmentTrendPoint(String.valueOf(d.get("_id")), toLong(d.get("enrolledCount"))))
                .toList();
    }

    private double computeAttendancePercentageForRange(String centreIdFilter, LocalDate start, LocalDate end) {
        Criteria criteria = new Criteria().andOperator(
                buildScopeCriteria(centreIdFilter, true),
                Criteria.where("date").gte(start).lte(end)
        );
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group()
                        .count().as("total")
                        .sum(ConditionalOperators.when(
                                Criteria.where("status").in(AttendanceStatus.PRESENT.name(), AttendanceStatus.LATE.name())
                        ).then(1).otherwise(0)).as("present")
        );
        Document doc = mongoTemplate.aggregate(agg, "attendance", Document.class).getUniqueMappedResult();
        if (doc == null) {
            return 0.0;
        }
        long total = toLong(doc.get("total"));
        long present = toLong(doc.get("present"));
        return total == 0 ? 0.0 : roundOneDecimal((present * 100.0) / total);
    }

    private double computeAverageAcademicPercentage(String centreIdFilter) {
        Criteria criteria = buildScopeCriteria(centreIdFilter, true);
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group().avg("percentage").as("avg")
        );
        Document doc = mongoTemplate.aggregate(agg, "student_progress", Document.class).getUniqueMappedResult();
        if (doc == null || doc.get("avg") == null) {
            return 0.0;
        }
        return roundOneDecimal(toDouble(doc.get("avg")));
    }

    private Criteria buildScopeCriteria(String centreIdFilter, boolean allowStudentSelfScope) {
        if (allowStudentSelfScope && accessScopeService.isStudent()) {
            Student me = accessScopeService.getCurrentStudentProfile();
            return Criteria.where("studentId").is(me.getId());
        }
        Optional<List<String>> allowed = accessScopeService.getAllowedCentreIds();
        if (allowed.isPresent()) {
            if (centreIdFilter != null && !centreIdFilter.isBlank()) {
                accessScopeService.assertCanAccessCentre(centreIdFilter);
                return Criteria.where("centreId").is(centreIdFilter);
            }
            return Criteria.where("centreId").in(allowed.get());
        }
        if (centreIdFilter != null && !centreIdFilter.isBlank()) {
            return Criteria.where("centreId").is(centreIdFilter);
        }
        return new Criteria();
    }

    private long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private double toDouble(Object val) {
        return val instanceof Number n ? n.doubleValue() : 0.0;
    }

    private double roundOneDecimal(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
