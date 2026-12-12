import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { CalendarCheck2, FileDown, GraduationCap, TrendingUp } from 'lucide-react';
import { ErrorBanner } from '../components/StateViews';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, todayIso, triggerBlobDownload } from '../utils/formatters';

export const ReportsPage: React.FC = () => {
  const [centreId, setCentreId] = useState('');
  const [classId, setClassId] = useState('');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');
  const [status, setStatus] = useState('');
  const [subject, setSubject] = useState('');

  const [downloading, setDownloading] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
  });

  const classesQuery = useQuery({
    queryKey: ['classes', centreId || 'all'],
    queryFn: () => emsApi.listClasses(centreId || undefined),
  });

  const runExport = async (kind: 'attendance' | 'students' | 'progress') => {
    setError(null);
    setDownloading(kind);
    try {
      const common: Record<string, string> = {};
      if (centreId) common.centreId = centreId;
      if (classId) common.classId = classId;

      if (kind === 'attendance') {
        if (dateFrom) common.dateFrom = dateFrom;
        if (dateTo) common.dateTo = dateTo;
        const blob = await emsApi.exportAttendanceCsv(common);
        triggerBlobDownload(blob, `attendance-report-${todayIso()}.csv`);
      } else if (kind === 'students') {
        if (status) common.status = status;
        const blob = await emsApi.exportStudentsCsv(common);
        triggerBlobDownload(blob, `students-directory-${todayIso()}.csv`);
      } else {
        if (dateFrom) common.dateFrom = dateFrom;
        if (dateTo) common.dateTo = dateTo;
        if (subject) common.subject = subject;
        const blob = await emsApi.exportProgressCsv(common);
        triggerBlobDownload(blob, `academic-progress-${todayIso()}.csv`);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to download CSV report.'));
    } finally {
      setDownloading(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold text-navy-900">Reports & CSV Exports</h1>
        <p className="text-sm text-slate-500">
          Generate UTF-8 CSV spreadsheets from live database records for offline stakeholder review.
        </p>
      </div>

      {error && <ErrorBanner message={error} />}

      {/* Shared Filters */}
      <div className="card p-5 space-y-4">
        <h2 className="text-sm font-semibold text-navy-900">Report Filters</h2>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label className="label-text">Education Centre</label>
            <select
              value={centreId}
              onChange={(e) => {
                setCentreId(e.target.value);
                setClassId('');
              }}
              className="input-field"
            >
              <option value="">All Permitted Centres</option>
              {centresQuery.data?.content.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label-text">Class Batch</label>
            <select
              value={classId}
              onChange={(e) => setClassId(e.target.value)}
              className="input-field"
            >
              <option value="">All Classes</option>
              {classesQuery.data?.map((cls) => (
                <option key={cls.id} value={cls.id}>{cls.name} ({cls.centreName})</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label-text">Student Status (Student Export)</label>
            <select value={status} onChange={(e) => setStatus(e.target.value)} className="input-field">
              <option value="">All Statuses</option>
              <option value="ACTIVE">ACTIVE</option>
              <option value="INACTIVE">INACTIVE</option>
              <option value="GRADUATED">GRADUATED</option>
            </select>
          </div>
          <div>
            <label className="label-text">From Date (Attendance & Progress)</label>
            <input type="date" value={dateFrom} onChange={(e) => setDateFrom(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="label-text">To Date (Attendance & Progress)</label>
            <input type="date" value={dateTo} onChange={(e) => setDateTo(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="label-text">Subject (Progress Export)</label>
            <select value={subject} onChange={(e) => setSubject(e.target.value)} className="input-field">
              <option value="">All Subjects</option>
              <option value="Mathematics">Mathematics</option>
              <option value="English">English</option>
              <option value="Tamil">Tamil</option>
              <option value="Science">Science</option>
              <option value="Digital Literacy">Digital Literacy</option>
            </select>
          </div>
        </div>
      </div>

      {/* Export Cards */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
        <div className="card p-5 flex flex-col justify-between gap-4">
          <div>
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-teal-50 text-teal-700">
              <CalendarCheck2 className="h-5 w-5" />
            </div>
            <h3 className="mt-3 text-base font-bold text-navy-900">Attendance Report</h3>
            <p className="mt-1 text-xs text-slate-500">
              Daily attendance records with student ID, centre, class, status, and remarks.
            </p>
          </div>
          <button
            type="button"
            disabled={downloading !== null}
            onClick={() => runExport('attendance')}
            className="btn-teal w-full"
          >
            <FileDown className="h-4 w-4" />
            {downloading === 'attendance' ? 'Generating...' : 'Download Attendance CSV'}
          </button>
        </div>

        <div className="card p-5 flex flex-col justify-between gap-4">
          <div>
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-navy-800/10 text-navy-800">
              <GraduationCap className="h-5 w-5" />
            </div>
            <h3 className="mt-3 text-base font-bold text-navy-900">Student Directory</h3>
            <p className="mt-1 text-xs text-slate-500">
              Enrolled student roster with centre, class, school, village, and enrollment status.
            </p>
          </div>
          <button
            type="button"
            disabled={downloading !== null}
            onClick={() => runExport('students')}
            className="btn-primary w-full"
          >
            <FileDown className="h-4 w-4" />
            {downloading === 'students' ? 'Generating...' : 'Download Students CSV'}
          </button>
        </div>

        <div className="card p-5 flex flex-col justify-between gap-4">
          <div>
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-muted text-brand-blue">
              <TrendingUp className="h-5 w-5" />
            </div>
            <h3 className="mt-3 text-base font-bold text-navy-900">Academic Progress</h3>
            <p className="mt-1 text-xs text-slate-500">
              Subject scores, percentages, proficiency levels, and volunteer observations.
            </p>
          </div>
          <button
            type="button"
            disabled={downloading !== null}
            onClick={() => runExport('progress')}
            className="btn-secondary w-full border-navy-800 text-navy-900 hover:bg-slate-100"
          >
            <FileDown className="h-4 w-4" />
            {downloading === 'progress' ? 'Generating...' : 'Download Progress CSV'}
          </button>
        </div>
      </div>
    </div>
  );
};
