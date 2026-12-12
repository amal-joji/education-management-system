import React from 'react';

export const VisionsLogo: React.FC<{ compact?: boolean }> = ({ compact = false }) => (
  <div className="flex items-center gap-2.5 select-none">
    <svg
      width="34"
      height="34"
      viewBox="0 0 36 36"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
      className="shrink-0"
    >
      <rect width="36" height="36" rx="9" fill="#0F2942" />
      <path
        d="M9 12.5L18 24.5L27 12.5"
        stroke="#14B8A6"
        strokeWidth="3.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <circle cx="18" cy="11" r="2.6" fill="#FFFFFF" />
    </svg>
    {!compact && (
      <div className="leading-tight">
        <div className="text-sm font-bold tracking-tight text-navy-900">Visions EMS</div>
        <div className="text-[11px] font-medium text-teal-700">Tamil Nadu Centres</div>
      </div>
    )}
  </div>
);
