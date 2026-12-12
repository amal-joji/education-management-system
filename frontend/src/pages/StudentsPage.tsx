import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, Plus, Search } from 'lucide-react';
import { DataTable, Column } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate, todayIso } from '../utils/formatters';
import { EnrollmentStatus, Student } from '../utils/types';

export const StudentsPage: React.FC = () => {
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [q, setQ] = useState('');
  const [centreId, setCentreId] = useState('');
  const [classId, setClassId] = useState('');
  const [status, setStatus] = useState<EnrollmentStatus | ''>('');
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);

  const [form, setForm] = useState({
    fullName: '',
    dateOfBirth: '',
    gender: 'Female',
    centreId: '',
    classId: '',
    guardianName: '',
    guardianPhone: '',
    village: '',
    schoolName: '',
    enrollmentDate: todayIso(),
    notes: '',
    loginEmail: '',
    loginPassword: '',
  });
  const [formError, setFormError] = useState<string | null>(null);

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
  });

  const classesQuery = useQuery({
    queryKey: ['classes', form.centreId || centreId || 'all'],
    queryFn: () => emsApi.listClasses(form.centreId || centreId || undefined),
  });

  const studentsQuery = useQuery({
    queryKey: ['students', { q, centreId, classId, status, page }],
    queryFn: () =>
      emsApi.listStudents({
        q: q || undefined,
        centreId: centreId || undefined,
        classId: classId || undefined,
        status: status || undefined,
        page,
        size: 12,
      }),
  });

  const createMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => emsApi.createStudent(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['students'] });
      queryClient.invalidateQueries({ queryKey: ['analytics-dashboard'] });
      setModalOpen(false);
      setFormError(null);
      setForm({
        fullName: '',
        dateOfBirth: '',
        gender: 'Female',
        centreId: '',
        classId: '',
        guardianName: '',
        guardianPhone: '',
        village: '',
        schoolName: '',
        enrollmentDate: todayIso(),
        notes: '',
        loginEmail: '',
        loginPassword: '',
      });
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const centres = centresQuery.data?.content || [];
  const classes = classesQuery.data || [];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (!form.fullName.trim() || !form.centreId || !form.classId) {
      setFormError('Full name, education centre, and class are required.');
      return;
    }
    const payload: Record<string, unknown> = {
      fullName: form.fullName.trim(),
      gender: form.gender,
      centreId: form.centreId,
      classId: form.classId,
      guardianName: form.guardianName.trim() || undefined,
      guardianPhone: form.guardianPhone.trim() || undefined,
      village: form.village.trim() || undefined,
      schoolName: form.schoolName.trim() || undefined,
      enrollmentDate: form.enrollmentDate || undefined,
      dateOfBirth: form.dateOfBirth || undefined,
      notes: form.notes.trim() || undefined,
    };
    if (form.loginEmail.trim()) {
      payload.loginEmail = form.loginEmail.trim();
      payload.loginPassword = form.loginPassword;
    }
    createMutation.mutate(payload);
  };

  const columns: Column<Student>[] = [
    {
      key: 'studentCode',
      header: 'Student ID',
      render: (s) => <span className="font-mono text-xs font-semibold text-navy-800">{s.studentCode}</span>,
    },
    {
      key: 'fullName',
      header: 'Name',
      render: (s) => (
        <div>
          <p className="font-semibold text-navy-900">{s.fullName}</p>
          <p className="text-xs text-slate-500">{s.village || '—'}</p>
        </div>
      ),
    },
    {
      key: 'centre',
      header: 'Centre & Class',
      render: (s) => (
        <div>
          <p className="text-sm text-slate-800">{s.centreName}</p>
          <p className="text-xs text-slate-500">{s.className}</p>
        </div>
      ),
    },
    {
      key: 'enrollmentDate',
      header: 'Enrolled',
      render: (s) => <span className="text-xs text-slate-600">{formatDate(s.enrollmentDate)}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (s) => <StatusBadge value={s.enrollmentStatus} />,
    },
    {
      key: 'actions',
      header: '',
      className: 'text-right',
      render: (s) => (
        <button
          type="button"
          onClick={() => navigate(`/students/${s.id}`)}
          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-navy-800 hover:bg-slate-50"
        >
          <Eye className="h-3.5 w-3.5" />
          Profile
        </button>
      ),
    },
  ];

  const students = studentsQuery.data?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Student Directory</h1>
          <p className="text-sm text-slate-500">
            Search, filter, and manage student enrollments across learning hubs.
          </p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setModalOpen(true)}
            className="btn-teal"
          >
            <Plus className="h-4 w-4" />
            Register Student
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="card p-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="search"
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
            placeholder="Search name, ID, village..."
            className="input-field pl-9"
          />
        </div>

        <select
          value={centreId}
          onChange={(e) => {
            setCentreId(e.target.value);
            setClassId('');
            setPage(0);
          }}
          className="input-field"
          aria-label="Filter by centre"
        >
          <option value="">All Centres</option>
          {centres.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>

        <select
          value={classId}
          onChange={(e) => {
            setClassId(e.target.value);
            setPage(0);
          }}
          className="input-field"
          aria-label="Filter by class"
        >
          <option value="">All Classes</option>
          {classes
            .filter((cls) => !centreId || cls.centreId === centreId)
            .map((cls) => (
              <option key={cls.id} value={cls.id}>
                {cls.name} ({cls.centreName})
              </option>
            ))}
        </select>

        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as EnrollmentStatus | '');
            setPage(0);
          }}
          className="input-field"
          aria-label="Filter by enrollment status"
        >
          <option value="">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="GRADUATED">Graduated</option>
          <option value="TRANSFERRED">Transferred</option>
        </select>
      </div>

      {studentsQuery.isError && (
        <ErrorBanner
          message={extractErrorMessage(studentsQuery.error)}
          onRetry={() => studentsQuery.refetch()}
        />
      )}

      {studentsQuery.isLoading ? (
        <LoadingSpinner label="Loading student directory..." />
      ) : students.length === 0 ? (
        <EmptyState
          title="No students match your filters"
          description="Try clearing search filters or register a new student."
        />
      ) : (
        <DataTable
          data={students}
          columns={columns}
          keyExtractor={(s) => s.id}
          page={studentsQuery.data?.page ?? 0}
          totalPages={studentsQuery.data?.totalPages ?? 1}
          totalElements={studentsQuery.data?.totalElements}
          onPageChange={setPage}
          mobileRender={(s) => (
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="font-mono text-[11px] font-semibold text-teal-700">{s.studentCode}</p>
                <p className="text-sm font-semibold text-navy-900">{s.fullName}</p>
                <p className="text-xs text-slate-500">
                  {s.centreName} · {s.className}
                </p>
                <div className="mt-2">
                  <StatusBadge value={s.enrollmentStatus} />
                </div>
              </div>
              <button
                type="button"
                onClick={() => navigate(`/students/${s.id}`)}
                className="btn-secondary px-3 py-1.5 text-xs"
              >
                View
              </button>
            </div>
          )}
        />
      )}

      {/* Register Student Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Register New Student"
        subtitle="Student ID (VGE-YYYY-XXXX) is automatically generated on save."
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label-text">Full Name *</label>
              <input
                type="text"
                required
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                className="input-field"
                placeholder="e.g. Ananya Ramesh"
              />
            </div>
            <div>
              <label className="label-text">Education Centre *</label>
              <select
                required
                value={form.centreId}
                onChange={(e) => setForm({ ...form, centreId: e.target.value, classId: '' })}
                className="input-field"
              >
                <option value="">Select centre</option>
                {centres.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Class Batch *</label>
              <select
                required
                value={form.classId}
                onChange={(e) => setForm({ ...form, classId: e.target.value })}
                className="input-field"
                disabled={!form.centreId}
              >
                <option value="">Select class</option>
                {classes
                  .filter((cls) => cls.centreId === form.centreId)
                  .map((cls) => (
                    <option key={cls.id} value={cls.id}>
                      {cls.name}
                    </option>
                  ))}
              </select>
            </div>
            <div>
              <label className="label-text">Gender</label>
              <select
                value={form.gender}
                onChange={(e) => setForm({ ...form, gender: e.target.value })}
                className="input-field"
              >
                <option value="Female">Female</option>
                <option value="Male">Male</option>
                <option value="Other">Other</option>
              </select>
            </div>
            <div>
              <label className="label-text">Date of Birth</label>
              <input
                type="date"
                value={form.dateOfBirth}
                onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Village / Town</label>
              <input
                type="text"
                value={form.village}
                onChange={(e) => setForm({ ...form, village: e.target.value })}
                className="input-field"
                placeholder="e.g. Kilpennathur"
              />
            </div>
            <div>
              <label className="label-text">Day School</label>
              <input
                type="text"
                value={form.schoolName}
                onChange={(e) => setForm({ ...form, schoolName: e.target.value })}
                className="input-field"
                placeholder="Govt High School"
              />
            </div>
            <div>
              <label className="label-text">Guardian Name</label>
              <input
                type="text"
                value={form.guardianName}
                onChange={(e) => setForm({ ...form, guardianName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Guardian Phone</label>
              <input
                type="text"
                value={form.guardianPhone}
                onChange={(e) => setForm({ ...form, guardianPhone: e.target.value })}
                className="input-field"
                placeholder="+91 98765 43210"
              />
            </div>
            <div>
              <label className="label-text">Portal Login Email (Optional)</label>
              <input
                type="email"
                value={form.loginEmail}
                onChange={(e) => setForm({ ...form, loginEmail: e.target.value })}
                className="input-field"
                placeholder="student@student.visions-ems.org"
              />
            </div>
            <div>
              <label className="label-text">Portal Password (If Email Set)</label>
              <input
                type="password"
                value={form.loginPassword}
                onChange={(e) => setForm({ ...form, loginPassword: e.target.value })}
                className="input-field"
                placeholder="Min 8 characters"
              />
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={createMutation.isPending} className="btn-primary">
              {createMutation.isPending ? 'Registering...' : 'Register Student'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
