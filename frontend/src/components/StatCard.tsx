import React from 'react';
import { LucideIcon } from 'lucide-react';

interface StatCardProps {
  title: string;
  value: string | number;
  subtitle?: string;
  icon: LucideIcon;
  tone?: 'navy' | 'teal' | 'blue' | 'amber';
}

const TONE_MAP = {
  navy: 'bg-navy-800/10 text-navy-800',
  teal: 'bg-teal-50 text-teal-700',
  blue: 'bg-brand-muted text-brand-blue',
  amber: 'bg-amber-50 text-amber-700',
};

export const StatCard: React.FC<StatCardProps> = ({
  title,
  value,
  subtitle,
  icon: Icon,
  tone = 'teal',
}) => (
  <div className="card p-5 flex items-start justify-between gap-4">
    <div className="min-w-0">
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{title}</p>
      <p className="mt-2 text-2xl font-bold tracking-tight text-navy-900">{value}</p>
      {subtitle && <p className="mt-1 text-xs text-slate-500 truncate">{subtitle}</p>}
    </div>
    <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${TONE_MAP[tone]}`}>
      <Icon className="h-5 w-5" />
    </div>
  </div>
);
