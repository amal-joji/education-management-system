import React from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  AttendanceTrendPoint,
  CentreAttendanceStat,
  EnrollmentTrendPoint,
  SubjectPerformanceStat,
} from '../utils/types';

export const AttendanceTrendChart: React.FC<{ data: AttendanceTrendPoint[] }> = ({ data }) => (
  <div className="h-64 w-full">
    <ResponsiveContainer width="100%" height="100%">
      <AreaChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 0 }}>
        <defs>
          <linearGradient id="attFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="5%" stopColor="#0D9488" stopOpacity={0.28} />
            <stop offset="95%" stopColor="#0D9488" stopOpacity={0.02} />
          </linearGradient>
        </defs>
        <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
        <XAxis dataKey="period" tick={{ fontSize: 11, fill: '#64748B' }} tickFormatter={(v) => String(v).slice(5)} />
        <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: '#64748B' }} unit="%" />
        <Tooltip
          contentStyle={{ borderRadius: 10, borderColor: '#E2E8F0', fontSize: 12 }}
          formatter={(value: number) => [`${value}%`, 'Attendance']}
        />
        <Area
          type="monotone"
          dataKey="attendancePercentage"
          stroke="#0D9488"
          strokeWidth={2.2}
          fill="url(#attFill)"
        />
      </AreaChart>
    </ResponsiveContainer>
  </div>
);

export const CentreAttendanceChart: React.FC<{ data: CentreAttendanceStat[] }> = ({ data }) => (
  <div className="h-64 w-full">
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
        <XAxis
          dataKey="centreName"
          tick={{ fontSize: 11, fill: '#64748B' }}
          tickFormatter={(v) => String(v).split(' ')[0]}
        />
        <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: '#64748B' }} unit="%" />
        <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#E2E8F0', fontSize: 12 }} />
        <Legend wrapperStyle={{ fontSize: 12 }} />
        <Bar dataKey="attendancePercentage" name="Attendance %" fill="#0F2942" radius={[6, 6, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  </div>
);

export const SubjectPerformanceChart: React.FC<{ data: SubjectPerformanceStat[] }> = ({ data }) => (
  <div className="h-64 w-full">
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
        <XAxis dataKey="subject" tick={{ fontSize: 11, fill: '#64748B' }} />
        <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: '#64748B' }} unit="%" />
        <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#E2E8F0', fontSize: 12 }} />
        <Bar dataKey="averagePercentage" name="Average Score %" fill="#2B6CB0" radius={[6, 6, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  </div>
);

export const EnrollmentTrendChart: React.FC<{ data: EnrollmentTrendPoint[] }> = ({ data }) => (
  <div className="h-64 w-full">
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
        <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#64748B' }} />
        <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#64748B' }} />
        <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#E2E8F0', fontSize: 12 }} />
        <Line
          type="monotone"
          dataKey="enrolledCount"
          name="New Enrollments"
          stroke="#0D9488"
          strokeWidth={2.5}
          dot={{ r: 4, fill: '#0F2942' }}
        />
      </LineChart>
    </ResponsiveContainer>
  </div>
);
