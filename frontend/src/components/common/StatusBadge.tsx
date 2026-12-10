import React from 'react';
import type { EventStatus } from '../../types';

const STATUS_MAP: Record<EventStatus, { label: string; classes: string }> = {
  PUBLISHED: { label: 'Published', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  DRAFT: { label: 'Draft', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  REGISTRATIONS_CLOSED: { label: 'Registrations Closed', classes: 'bg-amber-50 text-amber-800 border-amber-200' },
  CANCELLED: { label: 'Cancelled', classes: 'bg-rose-50 text-rose-700 border-rose-200' },
  TAKEN_DOWN: { label: 'Taken Down', classes: 'bg-red-100 text-red-800 border-red-300' },
};

export const StatusBadge: React.FC<{ status: EventStatus }> = ({ status }) => {
  const cfg = STATUS_MAP[status] || STATUS_MAP.DRAFT;
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${cfg.classes}`}>
      {cfg.label}
    </span>
  );
};
