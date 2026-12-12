import React, { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, CalendarCheck2, Edit3, GraduationCap, MapPin, Phone, School } from 'lucide-react';
import { Modal } from '../components/Modal';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate } from '../utils/formatters';
import { EnrollmentStatus } from '../utils/types';

export const StudentProfilePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const queryClient = useQueryClient();

  const [editOpen, setEditOpen] = useState(false);
  const [editError, setEditError] = useState<string | null>(null);

  const studentQuery = useQuery({
    queryKey: ['student', id],
    queryFn: () => emsApi.getStudent(id!),
    enabled: Boolean(id),
  });

  const attendanceQuery = useQuery({
    queryKey: ['student-attendance', id],
    queryFn: () => emsApi.listAttendance({ studentId: id, page: 0, size: 10 }),
    enabled: Boolean(id),
  });

  const now = new Date();
  const monthlySummaryQuery = useQuery({
    queryKey: ['student-monthly-summary', id, now.getFullYear(), now.getMonth() + 1],
    queryFn: () =>
      emsApi.getMonthlyAttendanceSummary({
        year: now.getFullYear(),
        month: now.getMonth() + 1,
        studentId: id,
      }),
    enabled: Boolean(id),
  });

  const progressQuery = useQuery({
    queryKey: ['student-progress', id],
    queryFn: () => emsApi.listProgress({ studentId: id, page: 0, size: 12 }),
    enabled: Boolean(id),
  });

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
    enabled: isAdmin,
  });

  const classesQuery = useQuery({
    queryKey: ['classes'],
    queryFn: () => emsApi.listClasses(),
    enabled: isAdmin,
  });

  const [editForm, setEditForm] = useState({
    fullName: '',
    centreId: '',
    classId: '',
    village: '',
    schoolName: '',
    guardianName: '',
    guardianPhone: '',
    enrollmentStatus: 'ACTIVE' as EnrollmentStatus,
    notes: '',
  });

  const updateMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => emsApi.updateStudent(id!, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['student', id] });
      queryClient.invalidateQueries({ queryKey: ['students'] });
      setEditOpen(false);
      setEditError(null);
    },
    onError: (err) => setEditError(extractErrorMessage(err)),
  });

  if (studentQuery.isLoading) {
    return <LoadingSpinner label="Loading student profile..." />;
  }

  if (studentQuery.isError || !studentQuery.data) {
    return (
      <ErrorBanner
        message={extractErrorMessage(studentQuery.error, 'Unable to load student profile.')}
        onRetry={() => studentQuery.refetch()}
      />
    );
  }

  const student = studentQuery.data;
  const summary = monthlySummaryQuery.data;

  const openEdit = () => {
    setEditForm({
      fullName: student.fullName,
      centreId: student.centreId,
      classId: student.classId,
      village: student.village || '',
      schoolName: student.schoolName || '',
      guardianName: student.guardianName || '',
      guardianPhone: student.guardianPhone || '',
      enrollmentStatus: student.enrollmentStatus,
      notes: student.notes || '',
    });
    setEditOpen(true);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <button type="button" onClick={() => navigate(-1)} className="btn-secondary px-3 py-2">
            <ArrowLeft className="h-4 w-4" />
          </button>
          <div>
            <div className="flex items-center gap-2.5">
              <h1 className="text-xl font-bold text-navy-900">{student.fullName}</h1>
              <StatusBadge value={student.enrollmentStatus} />
            </div>
            <p className="text-sm text-slate-500">
              <span className="font-mono font-semibold text-teal-700">{student.studentCode}</span> ·{' '}
              {student.centreName} · {student.className}
            </p>
          </div>
        </div>

        {isAdmin && (
          <button type="button" onClick={openEdit} className="btn-primary">
            <Edit3 className="h-4 w-4" />
            Edit Profile
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Profile Details */}
        <div className="card p-5 space-y-4">
          <h2 className="text-sm font-semibold text-navy-900">Student Details</h2>
          <dl className="space-y-3 text-sm">
            <div className="flex items-start gap-2.5">
              <MapPin className="h-4 w-4 text-slate-400 mt-0.5" />
              <div>
                <dt className="text-xs text-slate-500">Village / Town</dt>
                <dd className="font-medium text-navy-900">{student.village || '—'}</dd>
              </div>
            </div>
            <div className="flex items-start gap-2.5">
              <School className="h-4 w-4 text-slate-400 mt-0.5" />
              <div>
                <dt className="text-xs text-slate-500">Day School</dt>
                <dd className="font-medium text-navy-900">{student.schoolName || '—'}</dd>
              </div>
            </div>
            <div className="flex items-start gap-2.5">
              <GraduationCap className="h-4 w-4 text-slate-400 mt-0.5" />
              <div>
                <dt className="text-xs text-slate-500">Enrolled Since</dt>
                <dd className="font-medium text-navy-900">{formatDate(student.enrollmentDate)}</dd>
              </div>
            </div>
            <div className="flex items-start gap-2.5">
              <Phone className="h-4 w-4 text-slate-400 mt-0.5" />
              <div>
                <dt className="text-xs text-slate-500">Guardian</dt>
                <dd className="font-medium text-navy-900">
                  {student.guardianName || '—'}
                  {student.guardianPhone ? ` (${student.guardianPhone})` : ''}
                </dd>
              </div>
            </div>
          </dl>
          {student.notes && (
            <div className="rounded-lg bg-slate-50 p-3 text-xs text-slate-600 border border-slate-100">
              <span className="font-semibold text-navy-900 block mb-1">Notes</span>
              {student.notes}
            </div>
          )}
        </div>

        {/* Attendance Summary & Recent */}
        <div className="card p-5 lg:col-span-2 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-sm font-semibold text-navy-900 flex items-center gap-2">
              <CalendarCheck2 className="h-4 w-4 text-teal-600" />
              Attendance Overview (Current Month)
            </h2>
            {summary && (
              <span className="rounded-full bg-teal-50 px-3 py-1 text-xs font-semibold text-teal-700 border border-teal-200">
                {summary.attendancePercentage}% ({summary.presentCount}P · {summary.lateCount}L · {summary.absentCount}A)
              </span>
            )}
          </div>

          {(attendanceQuery.data?.content.length ?? 0) === 0 ? (
            <EmptyState title="No attendance history" description="No attendance records found for this student." />
          ) : (
            <div className="divide-y divide-slate-100">
              {attendanceQuery.data?.content.map((a) => (
                <div key={a.id} className="py-2.5 flex items-center justify-between text-sm">
                  <div>
                    <span className="font-medium text-navy-900">{formatDate(a.date)}</span>
                    {a.remarks && <span className="ml-2 text-xs text-slate-500">— {a.remarks}</span>}
                  </div>
                  <StatusBadge value={a.status} />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Academic Progress History */}
      <div className="card p-5">
        <h2 className="text-sm font-semibold text-navy-900 mb-4">Academic Progress & Volunteer Observations</h2>
        {(progressQuery.data?.content.length ?? 0) === 0 ? (
          <EmptyState title="No assessments yet" description="Scores and volunteer observations will appear here." />
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {progressQuery.data?.content.map((p) => (
              <div key={p.id} className="rounded-xl border border-slate-200/80 p-4">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold uppercase tracking-wide text-teal-700">{p.subject}</span>
                  <StatusBadge value={p.proficiencyLevel} />
                </div>
                <p className="mt-1 text-sm font-semibold text-navy-900">{p.assessmentTitle}</p>
                <p className="mt-1 text-xs text-slate-600">
                  Score: <strong>{p.score} / {p.maxScore}</strong> ({p.percentage}%) · {formatDate(p.recordedDate)}
                </p>
                {p.observation && <p className="mt-2 text-xs text-slate-600 bg-slate-50 p-2.5 rounded-lg">{p.observation}</p>}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Edit Modal */}
      <Modal open={editOpen} onClose={() => setEditOpen(false)} title="Edit Student Profile">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            updateMutation.mutate(editForm);
          }}
          className="space-y-4"
        >
          {editError && <ErrorBanner message={editError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label-text">Full Name</label>
              <input
                type="text"
                required
                value={editForm.fullName}
                onChange={(e) => setEditForm({ ...editForm, fullName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Centre</label>
              <select
                value={editForm.centreId}
                onChange={(e) => setEditForm({ ...editForm, centreId: e.target.value, classId: '' })}
                className="input-field"
              >
                {centresQuery.data?.content.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Class</label>
              <select
                value={editForm.classId}
                onChange={(e) => setEditForm({ ...editForm, classId: e.target.value })}
                className="input-field"
              >
                <option value="">Select class</option>
                {classesQuery.data
                  ?.filter((c) => c.centreId === editForm.centreId)
                  .map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
              </select>
            </div>
            <div>
              <label className="label-text">Enrollment Status</label>
              <select
                value={editForm.enrollmentStatus}
                onChange={(e) => setEditForm({ ...editForm, enrollmentStatus: e.target.value as EnrollmentStatus })}
                className="input-field"
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
                <option value="GRADUATED">GRADUATED</option>
                <option value="TRANSFERRED">TRANSFERRED</option>
              </select>
            </div>
            <div>
              <label className="label-text">Village</label>
              <input
                type="text"
                value={editForm.village}
                onChange={(e) => setEditForm({ ...editForm, village: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Guardian Name</label>
              <input
                type="text"
                value={editForm.guardianName}
                onChange={(e) => setEditForm({ ...editForm, guardianName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Guardian Phone</label>
              <input
                type="text"
                value={editForm.guardianPhone}
                onChange={(e) => setEditForm({ ...editForm, guardianPhone: e.target.value })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Notes</label>
              <textarea
                rows={2}
                value={editForm.notes}
                onChange={(e) => setEditForm({ ...editForm, notes: e.target.value })}
                className="input-field"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setEditOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" disabled={updateMutation.isPending} className="btn-primary">
              {updateMutation.isPending ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
