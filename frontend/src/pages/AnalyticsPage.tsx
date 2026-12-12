import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Award, Building2, CalendarCheck2, GraduationCap } from 'lucide-react';
import {
  AttendanceTrendChart,
  CentreAttendanceChart,
  EnrollmentTrendChart,
  SubjectPerformanceChart,
} from '../components/Charts';
import { StatCard } from '../components/StatCard';
import { EmptyState, ErrorBanner, SkeletonCards } from '../components/StateViews';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage } from '../utils/formatters';

export const AnalyticsPage: React.FC = () => {
  const [centreId, setCentreId] = useState('');
  const [days, setDays] = useState(30);

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
  });

  const analyticsQuery = useQuery({
    queryKey: ['analytics-dashboard', centreId || 'all', days],
    queryFn: () => emsApi.getDashboardAnalytics({ centreId: centreId || undefined, days }),
  });

  const data = analyticsQuery.data;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Stakeholder Analytics</h1>
          <p className="text-sm text-slate-500">
            Live database aggregations across attendance, enrollment, centres, and subjects.
          </p>
        </div>

        <div className="flex flex-wrap gap-2.5">
          <select
            value={centreId}
            onChange={(e) => setCentreId(e.target.value)}
            className="input-field w-auto"
            aria-label="Filter analytics by centre"
          >
            <option value="">All Permitted Centres</option>
            {centresQuery.data?.content.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>

          <select
            value={days}
            onChange={(e) => setDays(Number(e.target.value))}
            className="input-field w-auto"
            aria-label="Select date range"
          >
            <option value={14}>Last 14 Days</option>
            <option value={30}>Last 30 Days</option>
            <option value={90}>Last 90 Days</option>
          </select>
        </div>
      </div>

      {analyticsQuery.isError && (
        <ErrorBanner message={extractErrorMessage(analyticsQuery.error)} onRetry={() => analyticsQuery.refetch()} />
      )}

      {analyticsQuery.isLoading ? (
        <SkeletonCards count={4} />
      ) : data ? (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              title="Total Students"
              value={data.overview.totalStudents}
              subtitle={`${data.overview.activeStudents} active`}
              icon={GraduationCap}
              tone="navy"
            />
            <StatCard
              title="Today's Attendance"
              value={`${data.overview.todayAttendancePercentage}%`}
              subtitle={`Monthly avg: ${data.overview.monthlyAttendancePercentage}%`}
              icon={CalendarCheck2}
              tone="teal"
            />
            <StatCard
              title="Centres In Scope"
              value={data.overview.educationCentres}
              subtitle={`${data.overview.activeVolunteers} active volunteers`}
              icon={Building2}
              tone="blue"
            />
            <StatCard
              title="Academic Average"
              value={`${data.overview.averageAcademicPercentage}%`}
              subtitle="Across recorded assessments"
              icon={Award}
              tone="amber"
            />
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <div className="card p-5">
              <h2 className="text-sm font-semibold text-navy-900 mb-1">Attendance Trend ({days} Days)</h2>
              <p className="text-xs text-slate-500 mb-4">Daily attendance rate percentage</p>
              {data.attendanceTrends.length > 0 ? (
                <AttendanceTrendChart data={data.attendanceTrends} />
              ) : (
                <EmptyState title="No trend data" description="No attendance records in this window." />
              )}
            </div>

            <div className="card p-5">
              <h2 className="text-sm font-semibold text-navy-900 mb-1">Centre-wise Attendance (30 Days)</h2>
              <p className="text-xs text-slate-500 mb-4">Present + late ratio by learning hub</p>
              {data.centreAttendance.length > 0 ? (
                <CentreAttendanceChart data={data.centreAttendance} />
              ) : (
                <EmptyState title="No centre data" description="No centre records found." />
              )}
            </div>

            <div className="card p-5">
              <h2 className="text-sm font-semibold text-navy-900 mb-1">Subject-wise Performance</h2>
              <p className="text-xs text-slate-500 mb-4">Mean assessment score per subject</p>
              {data.subjectPerformance.length > 0 ? (
                <SubjectPerformanceChart data={data.subjectPerformance} />
              ) : (
                <EmptyState title="No subject scores" description="Record progress entries to view subject averages." />
              )}
            </div>

            <div className="card p-5">
              <h2 className="text-sm font-semibold text-navy-900 mb-1">Enrollment Trends</h2>
              <p className="text-xs text-slate-500 mb-4">Monthly student registrations</p>
              {data.enrollmentTrends.length > 0 ? (
                <EnrollmentTrendChart data={data.enrollmentTrends} />
              ) : (
                <EmptyState title="No enrollment trend" description="Add students with enrollment dates to view intake." />
              )}
            </div>
          </div>
        </>
      ) : null}
    </div>
  );
};
