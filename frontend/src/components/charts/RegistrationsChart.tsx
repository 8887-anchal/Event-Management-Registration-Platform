import React from 'react';

interface Point {
  date: string;
  count: number;
}

export const RegistrationsChart: React.FC<{ data: Point[] }> = ({ data }) => {
  if (!data || data.length === 0) {
    return (
      <div className="h-52 flex items-center justify-center text-sm text-slate-400 border border-dashed border-slate-200 rounded-xl">
        No registration timeline data yet
      </div>
    );
  }

  const maxCount = Math.max(...data.map((d) => d.count), 1);

  return (
    <div className="space-y-3">
      <div className="flex items-end gap-2 h-48 pt-6 pb-2 px-3 bg-slate-50 rounded-xl border border-slate-200 overflow-x-auto">
        {data.map((point) => {
          const heightPct = Math.max(8, Math.round((point.count / maxCount) * 100));
          return (
            <div key={point.date} className="flex-1 min-w-[44px] flex flex-col items-center h-full justify-end group">
              <span className="text-[11px] font-bold text-indigo-700 mb-1 opacity-80 group-hover:opacity-100">
                {point.count}
              </span>
              <div
                className="w-full max-w-[38px] rounded-t-lg bg-gradient-to-t from-indigo-600 to-cyan-500 transition-all group-hover:from-indigo-700 group-hover:to-cyan-400"
                style={{ height: `${heightPct}%` }}
                title={`${point.date}: ${point.count} registrations`}
              />
              <span className="text-[10px] text-slate-500 mt-2 truncate max-w-[60px]">
                {point.date.slice(5)}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
};
