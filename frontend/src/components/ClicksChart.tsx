import { useState } from 'react';
import { Bar, CartesianGrid, ComposedChart, Line, ResponsiveContainer, Tooltip, XAxis, YAxis, type TooltipContentProps } from 'recharts';
import type { NameType, ValueType } from 'recharts/types/component/DefaultTooltipContent';
import { BarChart3, Table2 } from 'lucide-react';
import type { DailyPoint } from '../lib/types';
import { formatDay, formatNumber } from '../lib/format';
import { cn } from '../lib/cn';

const SERIES = [
  { key: 'clicks', label: 'Clicks', color: 'var(--chart-1)' },
  { key: 'visitors', label: 'Unique visitors', color: 'var(--chart-2)' },
] as const;

function ChartTooltip({ active, payload, label }: TooltipContentProps<ValueType, NameType>) {
  if (!active || !payload?.length) return null;
  const point = payload[0]?.payload as DailyPoint;
  return (
    <div className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs shadow-lg dark:border-slate-700 dark:bg-slate-900">
      <p className="mb-1 font-medium text-slate-900 dark:text-white">{formatDay(String(label), { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' })}</p>
      {SERIES.map((s) => (
        <p key={s.key} className="flex items-center justify-between gap-6 text-slate-600 dark:text-slate-300">
          <span className="flex items-center gap-1.5">
            <span className="h-2 w-2 rounded-full" style={{ background: s.color }} aria-hidden />
            {s.label}
          </span>
          <span className="font-semibold text-slate-900 tabular-nums dark:text-white">{formatNumber(point[s.key])}</span>
        </p>
      ))}
    </div>
  );
}

/**
 * Clicks and unique visitors per day: one shared axis (same unit), bars for clicks, a line for visitors.
 * A table view is always available for exact values and accessibility.
 */
export function ClicksChart({ data, height = 260 }: { data: DailyPoint[]; height?: number }) {
  const [view, setView] = useState<'chart' | 'table'>('chart');
  const total = data.reduce((sum, p) => sum + p.clicks, 0);
  const tickInterval = data.length > 31 ? Math.ceil(data.length / 8) : data.length > 14 ? 4 : data.length > 7 ? 1 : 0;

  return (
    <div>
      <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
        <ul className="flex items-center gap-4 text-xs text-slate-600 dark:text-slate-300" aria-label="Legend">
          {SERIES.map((s) => (
            <li key={s.key} className="flex items-center gap-1.5">
              <span className={cn('inline-block', s.key === 'clicks' ? 'h-2.5 w-2.5 rounded-sm' : 'h-0.5 w-3 rounded-full')} style={{ background: s.color }} aria-hidden />
              {s.label}
            </li>
          ))}
        </ul>
        <div className="inline-flex rounded-lg border border-slate-200 p-0.5 dark:border-slate-700" role="group" aria-label="Display as">
          {(['chart', 'table'] as const).map((v) => (
            <button
              key={v}
              type="button"
              onClick={() => setView(v)}
              aria-pressed={view === v}
              className={cn(
                'inline-flex items-center gap-1 rounded-md px-2 py-1 text-xs font-medium',
                view === v ? 'bg-slate-100 text-slate-900 dark:bg-slate-800 dark:text-white' : 'text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white',
              )}
            >
              {v === 'chart' ? <BarChart3 className="h-3.5 w-3.5" aria-hidden /> : <Table2 className="h-3.5 w-3.5" aria-hidden />}
              {v === 'chart' ? 'Chart' : 'Table'}
            </button>
          ))}
        </div>
      </div>

      {view === 'chart' ? (
        <div className="relative" style={{ height }} role="img" aria-label={`Clicks per day over ${data.length} days, ${formatNumber(total)} in total. Switch to table view for exact values.`}>
          {total === 0 && (
            <div className="absolute inset-0 z-10 flex items-center justify-center">
              <p className="rounded-lg bg-white/90 px-3 py-1.5 text-sm text-slate-500 shadow-sm dark:bg-slate-900/90 dark:text-slate-400">No clicks in this period yet</p>
            </div>
          )}
          <ResponsiveContainer width="100%" height="100%">
            <ComposedChart data={data} margin={{ top: 8, right: 8, bottom: 0, left: -12 }}>
              <CartesianGrid vertical={false} stroke="var(--chart-grid)" strokeWidth={1} />
              <XAxis
                dataKey="date"
                tickFormatter={(d: string) => formatDay(d)}
                interval={tickInterval}
                tick={{ fill: 'var(--chart-axis)', fontSize: 11 }}
                tickLine={false}
                axisLine={{ stroke: 'var(--chart-grid)' }}
                minTickGap={12}
              />
              <YAxis allowDecimals={false} tick={{ fill: 'var(--chart-axis)', fontSize: 11 }} tickLine={false} axisLine={false} width={44} />
              <Tooltip content={ChartTooltip} cursor={{ fill: 'var(--chart-grid)', opacity: 0.5 }} />
              <Bar dataKey="clicks" name="Clicks" fill="var(--chart-1)" radius={[4, 4, 0, 0]} maxBarSize={28} isAnimationActive={false} />
              <Line
                type="linear"
                dataKey="visitors"
                name="Unique visitors"
                stroke="var(--chart-2)"
                strokeWidth={2}
                dot={data.length <= 31 ? { r: 2.5, fill: 'var(--chart-2)', stroke: 'var(--chart-surface)', strokeWidth: 1.5 } : false}
                activeDot={{ r: 4, stroke: 'var(--chart-surface)', strokeWidth: 2 }}
                isAnimationActive={false}
              />
            </ComposedChart>
          </ResponsiveContainer>
        </div>
      ) : (
        <div className="overflow-auto rounded-lg border border-slate-200 dark:border-slate-800" style={{ maxHeight: height }}>
          <table className="w-full text-sm">
            <caption className="sr-only">Clicks and unique visitors per day</caption>
            <thead className="sticky top-0 bg-slate-50 text-left text-xs text-slate-500 dark:bg-slate-800 dark:text-slate-400">
              <tr>
                <th scope="col" className="px-3 py-2 font-medium">Date</th>
                <th scope="col" className="px-3 py-2 text-right font-medium">Clicks</th>
                <th scope="col" className="px-3 py-2 text-right font-medium">Unique visitors</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {[...data].reverse().map((p) => (
                <tr key={p.date}>
                  <td className="px-3 py-1.5">{formatDay(p.date, { weekday: 'short', month: 'short', day: 'numeric' })}</td>
                  <td className="px-3 py-1.5 text-right tabular-nums">{formatNumber(p.clicks)}</td>
                  <td className="px-3 py-1.5 text-right tabular-nums">{formatNumber(p.visitors)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
