import React from 'react';

const STYLES: Record<string, string> = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PRESENT: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  ADVANCED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PROFICIENT: 'bg-teal-50 text-teal-700 border-teal-200',
  LATE: 'bg-amber-50 text-amber-700 border-amber-200',
  ON_LEAVE: 'bg-amber-50 text-amber-700 border-amber-200',
  DEVELOPING: 'bg-sky-50 text-sky-700 border-sky-200',
  ABSENT: 'bg-rose-50 text-rose-700 border-rose-200',
  NEEDS_SUPPORT: 'bg-rose-50 text-rose-700 border-rose-200',
  INACTIVE: 'bg-slate-100 text-slate-600 border-slate-200',
  GRADUATED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  TRANSFERRED: 'bg-slate-100 text-slate-600 border-slate-200',
  ADMIN: 'bg-navy-800 text-white border-navy-800',
  VOLUNTEER: 'bg-teal-600 text-white border-teal-600',
  STUDENT: 'bg-brand-blue text-white border-brand-blue',
};

export const StatusBadge: React.FC<{ value: string }> = ({ value }) => {
  const cls = STYLES[value] || 'bg-slate-100 text-slate-700 border-slate-200';
  const label = value.replace(/_/g, ' ');
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium ${cls}`}>
      {label}
    </span>
  );
};
