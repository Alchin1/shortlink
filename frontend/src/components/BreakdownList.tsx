import type { ReactNode } from 'react';
import type { Breakdown } from '../lib/types';
import { formatNumber } from '../lib/format';
import { Card } from './ui';

/** Ranked horizontal bars (single color: identity is the label, magnitude is the length). */
export function BreakdownList({ title, items, icon, emptyText = 'No data in this period' }: { title: string; items: Breakdown[]; icon?: ReactNode; emptyText?: string }) {
  const total = items.reduce((sum, item) => sum + item.value, 0);
  const max = Math.max(1, ...items.map((item) => item.value));
  return (
    <Card className="p-5">
      <h3 className="flex items-center gap-2 text-sm font-semibold text-slate-900 dark:text-white">
        {icon}
        {title}
      </h3>
      {items.length === 0 ? (
        <p className="mt-6 mb-2 text-center text-sm text-slate-500 dark:text-slate-400">{emptyText}</p>
      ) : (
        <ul className="mt-4 space-y-2.5">
          {items.map((item) => {
            const share = total ? Math.round((item.value / total) * 100) : 0;
            return (
              <li key={item.label} title={`${item.label}: ${formatNumber(item.value)} (${share}%)`}>
                <div className="mb-1 flex items-baseline justify-between gap-3 text-sm">
                  <span className="truncate text-slate-700 dark:text-slate-200">{item.label}</span>
                  <span className="shrink-0 text-slate-500 tabular-nums dark:text-slate-400">
                    <span className="font-medium text-slate-900 dark:text-white">{formatNumber(item.value)}</span> · {share}%
                  </span>
                </div>
                <div className="h-1.5 rounded-full bg-slate-100 dark:bg-slate-800" aria-hidden>
                  <div className="h-full rounded-full" style={{ width: `${(item.value / max) * 100}%`, background: 'var(--chart-1)' }} />
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
