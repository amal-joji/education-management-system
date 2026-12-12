import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Award, Building2, CalendarCheck2, TrendingUp } from 'lucide-react';
import { SubjectPerformanceChart } from '../components/Charts';
import { StatCard } from '../components/StatCard';
import { EmptyState, ErrorBanner, SkeletonCards } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate } from '../utils/formatters';

export const StudentDashboardPage: React.FC = () => {
  const navigate = useNavigate();

  const profileQuery = useQuery({
    queryKey: ['student-me'],
    queryFn: () => emsApi.getMyStudentProfile(),
  });

  const analyticsQuery = useQuery({
    queryKey: ['analytics-dashboard', 'student', 30],
    queryFn: () => emsApi.getDashboardAnalytics({ days: 30 }),
  });

  const attendanceQuery = useQuery({
    queryKey: ['my-attendance'],
    queryFn: () => emsApi.listAttendance({ page: 0, size: 6 }),
  });

  const progressQuery = useQuery({
    queryKey: ['my-progress'],
    queryFn: () => emsApi.listProgress({ page: 0, size: 6 }),
  });

  const student = profileQuery.data;
  const overview = analyticsQuery.data?.overview;
  const subjects = analyticsQuery.data?.subjectPerformance || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">
            Welcome{student ? `, ${student.fullName}` : ''}
          </h1>
          <p className="text-sm text-slate-500">
            {student
              ? `${student.studentCode} · ${student.centreName} · ${student.className}`
              : 'Your personal attendance and academic progress portal.'}
          </p>
        </div>
        {student && (
          <button
            type="button"
            onClick={() => navigate(`/students/${student.id}`)}
            className="btn-secondary"
          >
            View Full Profile
          </button>
        )}
      </div>

      {analyticsQuery.isError && (
        <ErrorBanner
          message={extractErrorMessage(analyticsQuery.error)}
          onRetry={() => analyticsQuery.refetch()}
        />
      )}

      {analyticsQuery.isLoading ? (
        <SkeletonCards count={3} />
      ) : overview ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <StatCard
            title="Monthly Attendance"
            value={`${overview.monthlyAttendancePercentage}%`}
            subtitle="This month's attendance rate"
            icon={CalendarCheck2}
            tone="teal"
          />
          <StatCard
            title="Average Score"
            value={`${overview.averageAcademicPercentage}%`}
            subtitle="Across recorded assessments"
            icon={Award}
            tone="navy"
          />
          <StatCard
            title="Learning Centre"
            value={student?.centreName || 'Assigned Hub'}
            subtitle={student?.className || ''}
            icon={Building2}
            tone="blue"
          />
        </div>
      ) : null}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-navy-900 flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-teal-600" />
              Subject Performance
            </h2>
          </div>
          {subjects.length > 0 ? (
            <SubjectPerformanceChart data={subjects} />
          ) : (
            <EmptyState title="No scores yet" description="Your subject averages will appear after assessments." />
          )}
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-navy-900">Recent Attendance</h2>
            <button type="button" onClick={() => navigate('/attendance')} className="text-xs font-medium text-teal-700 hover:underline">
              View all
            </button>
          </div>
          {(attendanceQuery.data?.content.length ?? 0) === 0 ? (
            <EmptyState title="No attendance history" description="Attendance entries will appear once recorded." />
          ) : (
            <div className="divide-y divide-slate-100">
              {attendanceQuery.data?.content.map((att) => (
                <div key={att.id} className="py-2.5 flex items-center justify-between text-sm">
                  <div>
                    <p className="font-medium text-navy-900">{formatDate(att.date)}</p>
                    {att.remarks && <p className="text-xs text-slate-500">{att.remarks}</p>}
                  </div>
                  <StatusBadge value={att.status} />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="card p-5">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-sm font-semibold text-navy-900">Recent Assessment Feedback</h2>
          <button type="button" onClick={() => navigate('/progress')} className="text-xs font-medium text-teal-700 hover:underline">
            Full academic history
          </button>
        </div>
        {(progressQuery.data?.content.length ?? 0) === 0 ? (
          <EmptyState title="No assessments recorded" description="Volunteer observations and scores will show here." />
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {progressQuery.data?.content.map((p) => (
              <div key={p.id} className="rounded-xl border border-slate-200/80 p-4">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold uppercase tracking-wide text-teal-700">{p.subject}</span>
                  <StatusBadge value={p.proficiencyLevel} />
                </div>
                <p className="mt-1 text-sm font-semibold text-navy-900">{p.assessmentTitle}</p>
                <p className="mt-1 text-xs text-slate-600">
                  Score: <strong>{p.score}/{p.maxScore}</strong> ({p.percentage}%) · {formatDate(p.recordedDate)}
                </p>
                {p.observation && (
                  <p className="mt-2 rounded-lg bg-slate-50 p-2.5 text-xs text-slate-600">
                    “{p.observation}”
                  </p>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
