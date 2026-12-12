import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Activity,
  Building2,
  CalendarCheck2,
  FileDown,
  GraduationCap,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import {
  AttendanceTrendChart,
  CentreAttendanceChart,
  EnrollmentTrendChart,
} from '../components/Charts';
import { StatCard } from '../components/StatCard';
import { EmptyState, ErrorBanner, SkeletonCards } from '../components/StateViews';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDateTime } from '../utils/formatters';

export const AdminDashboardPage: React.FC = () => {
  const navigate = useNavigate();

  const analyticsQuery = useQuery({
    queryKey: ['analytics-dashboard', 'all', 14],
    queryFn: () => emsApi.getDashboardAnalytics({ days: 14 }),
  });

  const logsQuery = useQuery({
    queryKey: ['activity-logs', 0, 8],
    queryFn: () => emsApi.listActivityLogs(0, 8),
  });

  const data = analyticsQuery.data;
  const overview = data?.overview;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Organization Overview</h1>
          <p className="text-sm text-slate-500">
            Real-time metrics across all Visions Global Empowerment India learning centres.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <button type="button" onClick={() => navigate('/students')} className="btn-secondary">
            <UserPlus className="h-4 w-4" />
            Manage Students
          </button>
          <button type="button" onClick={() => navigate('/reports')} className="btn-teal">
            <FileDown className="h-4 w-4" />
            Export Reports
          </button>
        </div>
      </div>

      {analyticsQuery.isError && (
        <ErrorBanner
          message={extractErrorMessage(analyticsQuery.error)}
          onRetry={() => analyticsQuery.refetch()}
        />
      )}

      {analyticsQuery.isLoading ? (
        <SkeletonCards count={4} />
      ) : overview ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard
            title="Active Students"
            value={overview.activeStudents}
            subtitle={`${overview.totalStudents} total enrolled`}
            icon={GraduationCap}
            tone="navy"
          />
          <StatCard
            title="Active Volunteers"
            value={overview.activeVolunteers}
            subtitle="Teaching across centres"
            icon={UserCheck}
            tone="teal"
          />
          <StatCard
            title="Education Centres"
            value={overview.educationCentres}
            subtitle="Rural Tamil Nadu hubs"
            icon={Building2}
            tone="blue"
          />
          <StatCard
            title="Monthly Attendance"
            value={`${overview.monthlyAttendancePercentage}%`}
            subtitle={`Today: ${overview.todayAttendancePercentage}% | Avg Score: ${overview.averageAcademicPercentage}%`}
            icon={CalendarCheck2}
            tone="amber"
          />
        </div>
      ) : null}

      {data && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className="card p-5">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-navy-900">14-Day Attendance Trend</h2>
                <p className="text-xs text-slate-500">Daily percentage across active centres</p>
              </div>
            </div>
            {data.attendanceTrends.length > 0 ? (
              <AttendanceTrendChart data={data.attendanceTrends} />
            ) : (
              <EmptyState title="No attendance records" description="Mark daily attendance to see trend charts." />
            )}
          </div>

          <div className="card p-5">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-navy-900">Student Enrollment Trend</h2>
                <p className="text-xs text-slate-500">Monthly student intake</p>
              </div>
            </div>
            {data.enrollmentTrends.length > 0 ? (
              <EnrollmentTrendChart data={data.enrollmentTrends} />
            ) : (
              <EmptyState title="No enrollment trend" description="Enroll students to track intake trends." />
            )}
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-2">
          <h2 className="text-sm font-semibold text-navy-900">Centre-wise 30-Day Attendance</h2>
          <p className="mb-4 text-xs text-slate-500">Comparison across active learning hubs</p>
          {data && data.centreAttendance.length > 0 ? (
            <CentreAttendanceChart data={data.centreAttendance} />
          ) : (
            <EmptyState title="No centre data" description="Add centres and attendance to view comparisons." />
          )}
        </div>

        <div className="card p-5">
          <div className="mb-4 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Activity className="h-4 w-4 text-teal-600" />
              <h2 className="text-sm font-semibold text-navy-900">Recent Activity</h2>
            </div>
          </div>
          {logsQuery.isLoading ? (
            <p className="text-xs text-slate-500">Loading recent actions...</p>
          ) : (logsQuery.data?.content.length ?? 0) === 0 ? (
            <p className="text-xs text-slate-500">No activity recorded yet.</p>
          ) : (
            <ul className="space-y-3">
              {logsQuery.data?.content.map((item) => (
                <li key={item.id} className="border-b border-slate-100 pb-2.5 last:border-0 last:pb-0">
                  <p className="text-xs font-medium text-navy-900">{item.summary}</p>
                  <p className="mt-0.5 text-[11px] text-slate-400">
                    {item.actorRole} · {formatDateTime(item.createdAt)}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
};
