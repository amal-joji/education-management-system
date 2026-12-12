import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Building2, CalendarCheck2, ClipboardEdit, GraduationCap, TrendingUp } from 'lucide-react';
import { AttendanceTrendChart, SubjectPerformanceChart } from '../components/Charts';
import { StatCard } from '../components/StatCard';
import { EmptyState, ErrorBanner, SkeletonCards } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage } from '../utils/formatters';

export const VolunteerDashboardPage: React.FC = () => {
  const navigate = useNavigate();

  const profileQuery = useQuery({
    queryKey: ['volunteer-me'],
    queryFn: () => emsApi.getMyVolunteerProfile(),
  });

  const analyticsQuery = useQuery({
    queryKey: ['analytics-dashboard', 'volunteer', 14],
    queryFn: () => emsApi.getDashboardAnalytics({ days: 14 }),
  });

  const volunteer = profileQuery.data;
  const analytics = analyticsQuery.data;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Volunteer Workspace</h1>
          <p className="text-sm text-slate-500">
            Manage attendance, student assessments, and observations for your assigned centres.
          </p>
        </div>
        <div className="flex flex-wrap gap-2.5">
          <button type="button" onClick={() => navigate('/attendance')} className="btn-teal">
            <CalendarCheck2 className="h-4 w-4" />
            Mark Attendance
          </button>
          <button type="button" onClick={() => navigate('/progress')} className="btn-primary">
            <ClipboardEdit className="h-4 w-4" />
            Add Progress
          </button>
        </div>
      </div>

      {volunteer && (
        <div className="card p-4 flex flex-wrap items-center justify-between gap-4 bg-teal-50/40 border-teal-200/70">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-sm font-semibold text-navy-900">{volunteer.fullName}</span>
              <span className="text-xs font-mono text-slate-500">{volunteer.volunteerCode}</span>
              <StatusBadge value={volunteer.status} />
            </div>
            <p className="mt-1 text-xs text-slate-600">
              Assigned Centres: <strong>{volunteer.assignedCentreNames.join(', ') || 'None assigned'}</strong>
              {volunteer.subjects.length > 0 ? ` · Subjects: ${volunteer.subjects.join(', ')}` : ''}
            </p>
          </div>
        </div>
      )}

      {analyticsQuery.isError && (
        <ErrorBanner
          message={extractErrorMessage(analyticsQuery.error)}
          onRetry={() => analyticsQuery.refetch()}
        />
      )}

      {analyticsQuery.isLoading ? (
        <SkeletonCards count={4} />
      ) : analytics ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard
            title="Assigned Students"
            value={analytics.overview.activeStudents}
            subtitle="Active in your centres"
            icon={GraduationCap}
            tone="navy"
          />
          <StatCard
            title="Assigned Centres"
            value={analytics.overview.educationCentres}
            subtitle="Permitted learning hubs"
            icon={Building2}
            tone="blue"
          />
          <StatCard
            title="Today's Attendance"
            value={`${analytics.overview.todayAttendancePercentage}%`}
            subtitle={`Monthly avg: ${analytics.overview.monthlyAttendancePercentage}%`}
            icon={CalendarCheck2}
            tone="teal"
          />
          <StatCard
            title="Avg Assessment Score"
            value={`${analytics.overview.averageAcademicPercentage}%`}
            subtitle="Across assigned students"
            icon={TrendingUp}
            tone="amber"
          />
        </div>
      ) : null}

      {analytics && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className="card p-5">
            <h2 className="text-sm font-semibold text-navy-900 mb-1">Centre Attendance Trend (14 Days)</h2>
            <p className="text-xs text-slate-500 mb-4">Permitted centre attendance performance</p>
            {analytics.attendanceTrends.length > 0 ? (
              <AttendanceTrendChart data={analytics.attendanceTrends} />
            ) : (
              <EmptyState title="No attendance data" description="Mark today's attendance to start tracking." />
            )}
          </div>

          <div className="card p-5">
            <h2 className="text-sm font-semibold text-navy-900 mb-1">Subject Performance</h2>
            <p className="text-xs text-slate-500 mb-4">Average score percentage by subject</p>
            {analytics.subjectPerformance.length > 0 ? (
              <SubjectPerformanceChart data={analytics.subjectPerformance} />
            ) : (
              <EmptyState title="No assessments yet" description="Record student progress to see subject averages." />
            )}
          </div>
        </div>
      )}
    </div>
  );
};
