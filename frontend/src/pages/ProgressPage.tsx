import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ClipboardList, Plus } from 'lucide-react';
import { Column, DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate, todayIso } from '../utils/formatters';
import { Assessment, ProficiencyLevel, StudentProgress } from '../utils/types';

const SUBJECTS = ['Mathematics', 'English', 'Tamil', 'Science', 'Digital Literacy'];

export const ProgressPage: React.FC = () => {
  const { hasRole } = useAuth();
  const canEdit = hasRole('ADMIN', 'VOLUNTEER');
  const queryClient = useQueryClient();

  const [tab, setTab] = useState<'progress' | 'assessments'>('progress');
  const [centreId, setCentreId] = useState('');
  const [subject, setSubject] = useState('');
  const [page, setPage] = useState(0);

  const [progressModalOpen, setProgressModalOpen] = useState(false);
  const [assessmentModalOpen, setAssessmentModalOpen] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [progressForm, setProgressForm] = useState({
    studentId: '',
    assessmentId: '',
    subject: 'Mathematics',
    assessmentTitle: '',
    score: 75,
    maxScore: 100,
    proficiencyLevel: '' as ProficiencyLevel | '',
    observation: '',
    recordedDate: todayIso(),
  });

  const [assessmentForm, setAssessmentForm] = useState({
    title: '',
    subject: 'Mathematics',
    centreId: '',
    classId: '',
    assessmentDate: todayIso(),
    maxScore: 100,
    term: 'Term 1',
    description: '',
  });

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
    enabled: canEdit,
  });

  const classesQuery = useQuery({
    queryKey: ['classes', assessmentForm.centreId || 'all'],
    queryFn: () => emsApi.listClasses(assessmentForm.centreId || undefined),
    enabled: canEdit,
  });

  const studentsQuery = useQuery({
    queryKey: ['students', 'for-progress', centreId],
    queryFn: () => emsApi.listStudents({ centreId: centreId || undefined, status: 'ACTIVE', page: 0, size: 100 }),
    enabled: canEdit,
  });

  const progressQuery = useQuery({
    queryKey: ['progress', { centreId, subject, page }],
    queryFn: () => emsApi.listProgress({ centreId: centreId || undefined, subject: subject || undefined, page, size: 15 }),
  });

  const assessmentsQuery = useQuery({
    queryKey: ['assessments', { centreId, subject }],
    queryFn: () => emsApi.listAssessments({ centreId: centreId || undefined, subject: subject || undefined, page: 0, size: 30 }),
  });

  const createProgressMutation = useMutation({
    mutationFn: () =>
      emsApi.recordProgress({
        studentId: progressForm.studentId,
        assessmentId: progressForm.assessmentId || undefined,
        subject: progressForm.subject,
        assessmentTitle: progressForm.assessmentTitle.trim(),
        score: Number(progressForm.score),
        maxScore: Number(progressForm.maxScore),
        proficiencyLevel: progressForm.proficiencyLevel || undefined,
        observation: progressForm.observation.trim() || undefined,
        recordedDate: progressForm.recordedDate || undefined,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['progress'] });
      queryClient.invalidateQueries({ queryKey: ['analytics-dashboard'] });
      setProgressModalOpen(false);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const createAssessmentMutation = useMutation({
    mutationFn: () => emsApi.createAssessment({ ...assessmentForm, maxScore: Number(assessmentForm.maxScore) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assessments'] });
      setAssessmentModalOpen(false);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const progressColumns: Column<StudentProgress>[] = [
    {
      key: 'date',
      header: 'Date',
      render: (p) => <span className="text-xs text-slate-600">{formatDate(p.recordedDate)}</span>,
    },
    {
      key: 'student',
      header: 'Student',
      render: (p) => (
        <div>
          <p className="font-semibold text-navy-900">{p.studentName}</p>
          <p className="font-mono text-xs text-slate-500">{p.studentCode}</p>
        </div>
      ),
    },
    {
      key: 'subject',
      header: 'Subject & Assessment',
      render: (p) => (
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-teal-700">{p.subject}</p>
          <p className="text-sm text-navy-900">{p.assessmentTitle}</p>
        </div>
      ),
    },
    {
      key: 'score',
      header: 'Score',
      render: (p) => (
        <span className="font-semibold text-navy-900">
          {p.score}/{p.maxScore} <span className="text-xs font-normal text-slate-500">({p.percentage}%)</span>
        </span>
      ),
    },
    {
      key: 'proficiency',
      header: 'Proficiency',
      render: (p) => <StatusBadge value={p.proficiencyLevel} />,
    },
    {
      key: 'observation',
      header: 'Observation',
      render: (p) => <span className="text-xs text-slate-600 line-clamp-2 max-w-xs">{p.observation || '—'}</span>,
    },
  ];

  const centres = centresQuery.data?.content || [];
  const assessments = assessmentsQuery.data?.content || [];
  const progressRows = progressQuery.data?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Academic Progress & Assessments</h1>
          <p className="text-sm text-slate-500">
            Track subject-wise scores, assessments, and volunteer learning observations.
          </p>
        </div>
        {canEdit && (
          <div className="flex flex-wrap gap-2.5">
            <button
              type="button"
              onClick={() => {
                setFormError(null);
                setAssessmentForm((prev) => ({ ...prev, centreId: centres[0]?.id || '' }));
                setAssessmentModalOpen(true);
              }}
              className="btn-secondary"
            >
              <ClipboardList className="h-4 w-4" />
              New Assessment
            </button>
            <button
              type="button"
              onClick={() => {
                setFormError(null);
                setProgressForm((prev) => ({
                  ...prev,
                  studentId: studentsQuery.data?.content[0]?.id || '',
                }));
                setProgressModalOpen(true);
              }}
              className="btn-teal"
            >
              <Plus className="h-4 w-4" />
              Record Progress
            </button>
          </div>
        )}
      </div>

      {/* Tabs & Filters */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
          <button
            type="button"
            onClick={() => setTab('progress')}
            className={`rounded-lg px-4 py-1.5 text-sm font-medium ${
              tab === 'progress' ? 'bg-navy-800 text-white' : 'text-slate-600'
            }`}
          >
            Student Progress
          </button>
          <button
            type="button"
            onClick={() => setTab('assessments')}
            className={`rounded-lg px-4 py-1.5 text-sm font-medium ${
              tab === 'assessments' ? 'bg-navy-800 text-white' : 'text-slate-600'
            }`}
          >
            Assessments
          </button>
        </div>

        <div className="flex flex-wrap gap-2">
          {canEdit && (
            <select
              value={centreId}
              onChange={(e) => {
                setCentreId(e.target.value);
                setPage(0);
              }}
              className="input-field w-auto"
              aria-label="Filter by centre"
            >
              <option value="">All Permitted Centres</option>
              {centres.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          )}
          <select
            value={subject}
            onChange={(e) => {
              setSubject(e.target.value);
              setPage(0);
            }}
            className="input-field w-auto"
            aria-label="Filter by subject"
          >
            <option value="">All Subjects</option>
            {SUBJECTS.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        </div>
      </div>

      {tab === 'progress' ? (
        progressQuery.isError ? (
          <ErrorBanner message={extractErrorMessage(progressQuery.error)} onRetry={() => progressQuery.refetch()} />
        ) : progressQuery.isLoading ? (
          <LoadingSpinner label="Loading progress records..." />
        ) : progressRows.length === 0 ? (
          <EmptyState title="No progress records yet" description="Record an assessment score and observation to begin." />
        ) : (
          <DataTable
            data={progressRows}
            columns={progressColumns}
            keyExtractor={(p) => p.id}
            page={progressQuery.data!.page}
            totalPages={progressQuery.data!.totalPages}
            totalElements={progressQuery.data!.totalElements}
            onPageChange={setPage}
            mobileRender={(p) => (
              <div className="space-y-1.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-teal-700">{p.subject}</span>
                  <StatusBadge value={p.proficiencyLevel} />
                </div>
                <p className="font-semibold text-navy-900">{p.studentName} — {p.assessmentTitle}</p>
                <p className="text-xs text-slate-600">
                  Score: <strong>{p.score}/{p.maxScore}</strong> ({p.percentage}%) · {formatDate(p.recordedDate)}
                </p>
                {p.observation && <p className="text-xs text-slate-500">{p.observation}</p>}
              </div>
            )}
          />
        )
      ) : assessments.length === 0 ? (
        <EmptyState title="No assessments created" description="Create an assessment to track evaluations across batches." />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {assessments.map((a: Assessment) => (
            <div key={a.id} className="card p-5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wide text-teal-700">{a.subject}</span>
                <span className="text-xs text-slate-500">{a.term}</span>
              </div>
              <h3 className="text-sm font-bold text-navy-900">{a.title}</h3>
              <p className="text-xs text-slate-500">{a.centreName} · {a.className}</p>
              <p className="text-xs text-slate-600">
                Date: <strong>{formatDate(a.assessmentDate)}</strong> · Max Score: <strong>{a.maxScore}</strong>
              </p>
              {a.description && <p className="text-xs text-slate-500 pt-1">{a.description}</p>}
            </div>
          ))}
        </div>
      )}

      {/* Record Progress Modal */}
      <Modal open={progressModalOpen} onClose={() => setProgressModalOpen(false)} title="Record Student Progress">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            createProgressMutation.mutate();
          }}
          className="space-y-4"
        >
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label-text">Student *</label>
              <select
                required
                value={progressForm.studentId}
                onChange={(e) => setProgressForm({ ...progressForm, studentId: e.target.value })}
                className="input-field"
              >
                <option value="">Select student</option>
                {studentsQuery.data?.content.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.fullName} ({s.studentCode}) — {s.centreName}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Subject *</label>
              <select
                value={progressForm.subject}
                onChange={(e) => setProgressForm({ ...progressForm, subject: e.target.value })}
                className="input-field"
              >
                {SUBJECTS.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Recorded Date</label>
              <input
                type="date"
                value={progressForm.recordedDate}
                onChange={(e) => setProgressForm({ ...progressForm, recordedDate: e.target.value })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Assessment Title *</label>
              <input
                type="text"
                required
                value={progressForm.assessmentTitle}
                onChange={(e) => setProgressForm({ ...progressForm, assessmentTitle: e.target.value })}
                className="input-field"
                placeholder="e.g. Unit 3 Fractions Quiz"
              />
            </div>
            <div>
              <label className="label-text">Score *</label>
              <input
                type="number"
                min={0}
                step="0.5"
                required
                value={progressForm.score}
                onChange={(e) => setProgressForm({ ...progressForm, score: Number(e.target.value) })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Max Score *</label>
              <input
                type="number"
                min={1}
                step="0.5"
                required
                value={progressForm.maxScore}
                onChange={(e) => setProgressForm({ ...progressForm, maxScore: Number(e.target.value) })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Volunteer Observation</label>
              <textarea
                rows={3}
                value={progressForm.observation}
                onChange={(e) => setProgressForm({ ...progressForm, observation: e.target.value })}
                className="input-field"
                placeholder="Describe strengths, participation, or topics needing revision..."
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setProgressModalOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" disabled={createProgressMutation.isPending} className="btn-primary">
              {createProgressMutation.isPending ? 'Saving...' : 'Save Progress'}
            </button>
          </div>
        </form>
      </Modal>

      {/* New Assessment Modal */}
      <Modal open={assessmentModalOpen} onClose={() => setAssessmentModalOpen(false)} title="Create Assessment">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            createAssessmentMutation.mutate();
          }}
          className="space-y-4"
        >
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label-text">Assessment Title *</label>
              <input
                type="text"
                required
                value={assessmentForm.title}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, title: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Subject *</label>
              <select
                value={assessmentForm.subject}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, subject: e.target.value })}
                className="input-field"
              >
                {SUBJECTS.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Term</label>
              <input
                type="text"
                value={assessmentForm.term}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, term: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Centre *</label>
              <select
                required
                value={assessmentForm.centreId}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, centreId: e.target.value, classId: '' })}
                className="input-field"
              >
                <option value="">Select centre</option>
                {centres.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Class *</label>
              <select
                required
                value={assessmentForm.classId}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, classId: e.target.value })}
                className="input-field"
              >
                <option value="">Select class</option>
                {classesQuery.data
                  ?.filter((c) => c.centreId === assessmentForm.centreId)
                  .map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
              </select>
            </div>
            <div>
              <label className="label-text">Date *</label>
              <input
                type="date"
                required
                value={assessmentForm.assessmentDate}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, assessmentDate: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Max Score *</label>
              <input
                type="number"
                min={1}
                required
                value={assessmentForm.maxScore}
                onChange={(e) => setAssessmentForm({ ...assessmentForm, maxScore: Number(e.target.value) })}
                className="input-field"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setAssessmentModalOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" disabled={createAssessmentMutation.isPending} className="btn-primary">
              {createAssessmentMutation.isPending ? 'Creating...' : 'Create Assessment'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
