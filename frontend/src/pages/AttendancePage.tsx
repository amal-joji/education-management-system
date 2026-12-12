import React, { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarCheck2, CheckCircle2, Save } from 'lucide-react';
import { Column, DataTable } from '../components/DataTable';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate, todayIso } from '../utils/formatters';
import { AttendanceRecord, AttendanceStatus } from '../utils/types';

export const AttendancePage: React.FC = () => {
  const { hasRole } = useAuth();
  const canMark = hasRole('ADMIN', 'VOLUNTEER');
  const queryClient = useQueryClient();

  const [tab, setTab] = useState<'mark' | 'history'>(canMark ? 'mark' : 'history');
  const [date, setDate] = useState(todayIso());
  const [centreId, setCentreId] = useState('');
  const [classId, setClassId] = useState('');

  // History filters
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [historyPage, setHistoryPage] = useState(0);

  // Bulk roster state: studentId -> { status, remarks }
  const [drafts, setDrafts] = useState<Record<string, { status: AttendanceStatus; remarks: string }>>({});
  const [saveBanner, setSaveBanner] = useState<string | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
    enabled: canMark,
  });

  const classesQuery = useQuery({
    queryKey: ['classes', centreId || 'all'],
    queryFn: () => emsApi.listClasses(centreId || undefined),
    enabled: canMark,
  });

  const centres = centresQuery.data?.content || [];
  const classes = (classesQuery.data || []).filter((c) => !centreId || c.centreId === centreId);

  // Auto-select first permitted centre & class for fast marking
  useEffect(() => {
    if (canMark && !centreId && centres.length > 0) {
      setCentreId(centres[0].id);
    }
  }, [canMark, centreId, centres]);

  useEffect(() => {
    if (canMark && centreId && !classId && classes.length > 0) {
      setClassId(classes[0].id);
    }
  }, [canMark, centreId, classId, classes]);

  const rosterQuery = useQuery({
    queryKey: ['students', 'roster', centreId, classId],
    queryFn: () => emsApi.listStudents({ centreId, classId, status: 'ACTIVE', page: 0, size: 100 }),
    enabled: canMark && tab === 'mark' && Boolean(centreId && classId),
  });

  const existingDayQuery = useQuery({
    queryKey: ['attendance', 'day', date, centreId, classId],
    queryFn: () => emsApi.listAttendance({ date, centreId, classId, page: 0, size: 100 }),
    enabled: canMark && tab === 'mark' && Boolean(centreId && classId && date),
  });

  // Sync drafts with roster & existing records
  useEffect(() => {
    const students = rosterQuery.data?.content || [];
    const existing = existingDayQuery.data?.content || [];
    const byStudent = new Map(existing.map((r) => [r.studentId, r]));

    const next: Record<string, { status: AttendanceStatus; remarks: string }> = {};
    for (const s of students) {
      const rec = byStudent.get(s.id);
      next[s.id] = {
        status: rec ? rec.status : 'PRESENT',
        remarks: rec?.remarks || '',
      };
    }
    setDrafts(next);
  }, [rosterQuery.data, existingDayQuery.data]);

  const bulkMutation = useMutation({
    mutationFn: () => {
      const students = rosterQuery.data?.content || [];
      return emsApi.markBulkAttendance({
        centreId,
        classId,
        date,
        records: students.map((s) => ({
          studentId: s.id,
          status: drafts[s.id]?.status || 'PRESENT',
          remarks: drafts[s.id]?.remarks || undefined,
        })),
      });
    },
    onSuccess: (saved) => {
      setSaveError(null);
      setSaveBanner(`Saved attendance for ${saved.length} students on ${formatDate(date)}.`);
      queryClient.invalidateQueries({ queryKey: ['attendance'] });
      queryClient.invalidateQueries({ queryKey: ['analytics-dashboard'] });
    },
    onError: (err) => {
      setSaveBanner(null);
      setSaveError(extractErrorMessage(err));
    },
  });

  const historyQuery = useQuery({
    queryKey: ['attendance', 'history', { startDate, endDate, centreId, classId, historyPage }],
    queryFn: () =>
      emsApi.listAttendance({
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        centreId: canMark ? centreId || undefined : undefined,
        classId: canMark ? classId || undefined : undefined,
        page: historyPage,
        size: 20,
      }),
    enabled: tab === 'history',
  });

  const now = new Date();
  const monthlyQuery = useQuery({
    queryKey: ['attendance-monthly-summary', now.getFullYear(), now.getMonth() + 1, centreId],
    queryFn: () =>
      emsApi.getMonthlyAttendanceSummary({
        year: now.getFullYear(),
        month: now.getMonth() + 1,
        centreId: canMark ? centreId || undefined : undefined,
      }),
  });

  const setAllStatus = (status: AttendanceStatus) => {
    setDrafts((prev) => {
      const copy = { ...prev };
      for (const k of Object.keys(copy)) {
        copy[k] = { ...copy[k], status };
      }
      return copy;
    });
  };

  const historyColumns: Column<AttendanceRecord>[] = [
    { key: 'date', header: 'Date', render: (r) => <span className="font-medium text-navy-900">{formatDate(r.date)}</span> },
    {
      key: 'student',
      header: 'Student',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900">{r.studentName}</p>
          <p className="font-mono text-xs text-slate-500">{r.studentCode}</p>
        </div>
      ),
    },
    {
      key: 'centre',
      header: 'Centre & Class',
      render: (r) => (
        <div>
          <p className="text-sm text-slate-700">{r.centreName}</p>
          <p className="text-xs text-slate-500">{r.className}</p>
        </div>
      ),
    },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge value={r.status} /> },
    { key: 'remarks', header: 'Remarks', render: (r) => <span className="text-xs text-slate-500">{r.remarks || '—'}</span> },
  ];

  const rosterStudents = rosterQuery.data?.content || [];
  const summary = monthlyQuery.data;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Attendance Management</h1>
          <p className="text-sm text-slate-500">
            {canMark
              ? 'Record daily class attendance or review historical attendance percentages.'
              : 'Review your daily attendance log and monthly attendance rate.'}
          </p>
        </div>

        {summary && (
          <div className="card px-4 py-2.5 flex items-center gap-3">
            <CalendarCheck2 className="h-5 w-5 text-teal-600" />
            <div>
              <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">This Month</p>
              <p className="text-sm font-bold text-navy-900">
                {summary.attendancePercentage}%{' '}
                <span className="font-normal text-xs text-slate-500">
                  ({summary.presentCount}P · {summary.lateCount}L · {summary.absentCount}A)
                </span>
              </p>
            </div>
          </div>
        )}
      </div>

      {canMark && (
        <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
          <button
            type="button"
            onClick={() => setTab('mark')}
            className={`rounded-lg px-4 py-1.5 text-sm font-medium transition-colors ${
              tab === 'mark' ? 'bg-navy-800 text-white' : 'text-slate-600 hover:text-navy-900'
            }`}
          >
            Mark Daily Attendance
          </button>
          <button
            type="button"
            onClick={() => setTab('history')}
            className={`rounded-lg px-4 py-1.5 text-sm font-medium transition-colors ${
              tab === 'history' ? 'bg-navy-800 text-white' : 'text-slate-600 hover:text-navy-900'
            }`}
          >
            Attendance History
          </button>
        </div>
      )}

      {tab === 'mark' && canMark ? (
        <div className="space-y-4">
          <div className="card p-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <label className="label-text">Date</label>
              <input
                type="date"
                value={date}
                max={todayIso()}
                onChange={(e) => {
                  setDate(e.target.value);
                  setSaveBanner(null);
                }}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Education Centre</label>
              <select
                value={centreId}
                onChange={(e) => {
                  setCentreId(e.target.value);
                  setClassId('');
                  setSaveBanner(null);
                }}
                className="input-field"
              >
                {centres.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Class Batch</label>
              <select
                value={classId}
                onChange={(e) => {
                  setClassId(e.target.value);
                  setSaveBanner(null);
                }}
                className="input-field"
              >
                {classes.map((cls) => (
                  <option key={cls.id} value={cls.id}>{cls.name}</option>
                ))}
              </select>
            </div>
          </div>

          {saveBanner && (
            <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800 flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-emerald-600" />
              <span>{saveBanner}</span>
            </div>
          )}
          {saveError && <ErrorBanner message={saveError} />}

          {rosterQuery.isLoading ? (
            <LoadingSpinner label="Loading class roster..." />
          ) : rosterStudents.length === 0 ? (
            <EmptyState title="No active students in this class" description="Select another class or enroll students first." />
          ) : (
            <div className="card overflow-hidden">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/70 px-4 py-3">
                <span className="text-xs font-semibold text-navy-900">
                  {rosterStudents.length} Active Students · {existingDayQuery.data?.content.length ? 'Updating saved roll' : 'New roll call'}
                </span>
                <div className="flex flex-wrap items-center gap-2">
                  <button type="button" onClick={() => setAllStatus('PRESENT')} className="btn-secondary px-2.5 py-1 text-xs">
                    Mark All Present
                  </button>
                  <button
                    type="button"
                    onClick={() => bulkMutation.mutate()}
                    disabled={bulkMutation.isPending}
                    className="btn-teal px-3 py-1.5 text-xs"
                  >
                    <Save className="h-3.5 w-3.5" />
                    {bulkMutation.isPending ? 'Saving...' : 'Save Attendance'}
                  </button>
                </div>
              </div>

              <div className="divide-y divide-slate-100">
                {rosterStudents.map((s) => {
                  const entry = drafts[s.id] || { status: 'PRESENT' as AttendanceStatus, remarks: '' };
                  return (
                    <div key={s.id} className="p-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <p className="text-sm font-semibold text-navy-900">{s.fullName}</p>
                        <p className="font-mono text-xs text-slate-500">{s.studentCode}</p>
                      </div>
                      <div className="flex flex-wrap items-center gap-2">
                        {(['PRESENT', 'LATE', 'ABSENT'] as AttendanceStatus[]).map((st) => (
                          <button
                            key={st}
                            type="button"
                            onClick={() =>
                              setDrafts((prev) => ({
                                ...prev,
                                [s.id]: { ...entry, status: st },
                              }))
                            }
                            className={`rounded-lg border px-3 py-1.5 text-xs font-semibold transition-colors ${
                              entry.status === st
                                ? st === 'PRESENT'
                                  ? 'bg-emerald-600 text-white border-emerald-600'
                                  : st === 'LATE'
                                    ? 'bg-amber-500 text-white border-amber-500'
                                    : 'bg-rose-600 text-white border-rose-600'
                                : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
                            }`}
                          >
                            {st}
                          </button>
                        ))}
                        <input
                          type="text"
                          value={entry.remarks}
                          onChange={(e) =>
                            setDrafts((prev) => ({
                              ...prev,
                              [s.id]: { ...entry, remarks: e.target.value },
                            }))
                          }
                          placeholder="Remarks (optional)"
                          className="input-field sm:w-44 py-1.5 text-xs"
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          <div className="card p-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label className="label-text">From Date</label>
              <input
                type="date"
                value={startDate}
                onChange={(e) => {
                  setStartDate(e.target.value);
                  setHistoryPage(0);
                }}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">To Date</label>
              <input
                type="date"
                value={endDate}
                onChange={(e) => {
                  setEndDate(e.target.value);
                  setHistoryPage(0);
                }}
                className="input-field"
              />
            </div>
            {canMark && (
              <>
                <div>
                  <label className="label-text">Centre</label>
                  <select
                    value={centreId}
                    onChange={(e) => {
                      setCentreId(e.target.value);
                      setClassId('');
                      setHistoryPage(0);
                    }}
                    className="input-field"
                  >
                    <option value="">All Permitted Centres</option>
                    {centres.map((c) => (
                      <option key={c.id} value={c.id}>{c.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label-text">Class</label>
                  <select
                    value={classId}
                    onChange={(e) => {
                      setClassId(e.target.value);
                      setHistoryPage(0);
                    }}
                    className="input-field"
                  >
                    <option value="">All Classes</option>
                    {classes.map((cls) => (
                      <option key={cls.id} value={cls.id}>{cls.name}</option>
                    ))}
                  </select>
                </div>
              </>
            )}
          </div>

          {historyQuery.isError && (
            <ErrorBanner message={extractErrorMessage(historyQuery.error)} onRetry={() => historyQuery.refetch()} />
          )}

          {historyQuery.isLoading ? (
            <LoadingSpinner label="Loading attendance history..." />
          ) : (historyQuery.data?.content.length ?? 0) === 0 ? (
            <EmptyState title="No attendance records found" description="Try widening your date or centre filters." />
          ) : (
            <DataTable
              data={historyQuery.data!.content}
              columns={historyColumns}
              keyExtractor={(r) => r.id}
              page={historyQuery.data!.page}
              totalPages={historyQuery.data!.totalPages}
              totalElements={historyQuery.data!.totalElements}
              onPageChange={setHistoryPage}
              mobileRender={(r) => (
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <p className="text-xs font-semibold text-teal-700">{formatDate(r.date)}</p>
                    <p className="text-sm font-semibold text-navy-900">{r.studentName}</p>
                    <p className="text-xs text-slate-500">{r.centreName}</p>
                  </div>
                  <StatusBadge value={r.status} />
                </div>
              )}
            />
          )}
        </div>
      )}
    </div>
  );
};
