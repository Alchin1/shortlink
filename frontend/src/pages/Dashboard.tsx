import { useEffect, useState } from 'react';
import { Link as RouterLink, useSearchParams } from 'react-router';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight, Globe, Link2, MousePointerClick, Plus, Search, Sparkles, LockKeyhole, Users } from 'lucide-react';
import { Button, Card, ErrorNotice, Input, Select, Skeleton, StatusBadge } from '../components/ui';
import { StatTile } from '../components/StatTile';
import { ClicksChart } from '../components/ClicksChart';
import { BreakdownList } from '../components/BreakdownList';
import { VerifyEmailBanner } from '../components/VerifyEmailBanner';
import { LinkFormDialog } from '../components/LinkFormDialog';
import { LinkActions } from '../components/LinkActions';
import { linksApi, statsApi } from '../lib/api';
import { useAuth } from '../hooks/useAuth';
import { useDebounce } from '../hooks/useDebounce';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { displayUrl } from '../lib/url';
import { formatCompact, formatDate, formatNumber, timeAgo } from '../lib/format';
import type { Link, LinkSort, LinkStatusFilter } from '../lib/types';
import { cn } from '../lib/cn';

const RANGES = [7, 30, 90] as const;
const PAGE_SIZE = 10;

export default function Dashboard() {
  useDocumentTitle('Dashboard');
  const { user } = useAuth();
  const [creating, setCreating] = useState(false);
  const [days, setDays] = useState<number>(30);

  const overview = useQuery({ queryKey: ['overview', days], queryFn: () => statsApi.overview(days), placeholderData: keepPreviousData });
  const data = overview.data;

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
      <VerifyEmailBanner />
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-sm text-slate-500 dark:text-slate-400">Dashboard</p>
          <h1 className="mt-1 text-2xl font-semibold tracking-tight text-slate-900 sm:text-3xl dark:text-white">
            Welcome back{user ? `, ${user.name.split(' ')[0]}` : ''}
          </h1>
        </div>
        <Button onClick={() => setCreating(true)} size="lg">
          <Plus className="h-4 w-4" aria-hidden /> New link
        </Button>
      </div>

      {overview.isError && (
        <div className="mt-6">
          <ErrorNotice message={overview.error.message} onRetry={() => overview.refetch()} />
        </div>
      )}

      <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatTile label="Total links" icon={<Link2 className="h-4 w-4" />} loading={!data} value={data && formatNumber(data.totalLinks)} detail={data && `${formatNumber(data.activeLinks)} active`} />
        <StatTile label="All-time clicks" icon={<MousePointerClick className="h-4 w-4" />} loading={!data} value={data && formatCompact(data.totalClicks)} detail="Across all your links" />
        <StatTile label={`Clicks · last ${days} days`} icon={<Sparkles className="h-4 w-4" />} loading={!data} value={data && formatCompact(data.clicks)} detail={data && `Since ${formatDate(data.series[0]?.date ?? new Date().toISOString())}`} />
        <StatTile label={`Unique visitors · ${days} days`} icon={<Users className="h-4 w-4" />} loading={!data} value={data && formatCompact(data.visitors)} detail="Counted per day, no cookies" />
      </div>

      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card className="p-5 lg:col-span-2">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-semibold text-slate-900 dark:text-white">Clicks over time</h2>
            <RangePicker value={days} onChange={setDays} />
          </div>
          {data ? <ClicksChart data={data.series} height={340} /> : <Skeleton className="h-[370px] w-full" />}
        </Card>
        <div className="grid gap-4">
          <Card className="p-5">
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white">Top links</h2>
            {!data ? (
              <div className="mt-4 space-y-3">
                <Skeleton className="h-5 w-full" />
                <Skeleton className="h-5 w-4/5" />
              </div>
            ) : data.topLinks.length === 0 ? (
              <p className="mt-4 text-sm text-slate-500 dark:text-slate-400">Your most-clicked links will appear here.</p>
            ) : (
              <ol className="mt-3 divide-y divide-slate-100 dark:divide-slate-800">
                {data.topLinks.map((link, index) => (
                  <li key={link.id}>
                    <RouterLink to={`/links/${link.id}`} className="flex items-center gap-3 py-2 text-sm hover:text-emerald-700 dark:hover:text-emerald-400">
                      <span className="w-4 font-mono text-xs text-slate-500 dark:text-slate-400">{index + 1}</span>
                      <span className="min-w-0 flex-1 truncate font-mono">/{link.code}</span>
                      <span className="font-medium tabular-nums">{formatCompact(link.clickCount)}</span>
                    </RouterLink>
                  </li>
                ))}
              </ol>
            )}
          </Card>
          <BreakdownList title={`Top referrers · ${days}d`} icon={<Globe className="h-4 w-4 text-slate-400" />} items={data?.referrers ?? []} />
        </div>
      </div>

      <LinksSection onCreate={() => setCreating(true)} />
      <LinkFormDialog open={creating} onClose={() => setCreating(false)} />
    </div>
  );
}

export function RangePicker({ value, onChange }: { value: number; onChange: (days: number) => void }) {
  return (
    <div className="inline-flex rounded-lg border border-slate-200 p-0.5 dark:border-slate-700" role="group" aria-label="Date range">
      {RANGES.map((range) => (
        <button
          key={range}
          type="button"
          aria-pressed={value === range}
          onClick={() => onChange(range)}
          className={cn(
            'rounded-md px-2.5 py-1 text-xs font-medium',
            value === range ? 'bg-slate-900 text-white dark:bg-white dark:text-slate-900' : 'text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white',
          )}
        >
          {range}d
        </button>
      ))}
    </div>
  );
}

function LinksSection({ onCreate }: { onCreate: () => void }) {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') ?? '';
  const status = (params.get('status') as LinkStatusFilter) || 'all';
  const sort = (params.get('sort') as LinkSort) || 'newest';
  const page = Math.max(0, Number(params.get('page') ?? 0) || 0);
  const [search, setSearch] = useState(q);
  const debounced = useDebounce(search.trim(), 300);

  const update = (changes: Record<string, string | number | null>) => {
    const next = new URLSearchParams(params);
    for (const [key, value] of Object.entries(changes)) {
      if (value === null || value === '' || (key === 'page' && value === 0) || (key === 'status' && value === 'all') || (key === 'sort' && value === 'newest')) next.delete(key);
      else next.set(key, String(value));
    }
    setParams(next, { replace: true });
  };

  useEffect(() => {
    if (debounced !== q) update({ q: debounced, page: 0 });
  }, [debounced]);

  const query = useQuery({
    queryKey: ['links', { q, status, sort, page }],
    queryFn: ({ signal }) => linksApi.list({ q, status, sort, page, size: PAGE_SIZE }, signal),
    placeholderData: keepPreviousData,
  });
  const result = query.data;
  const filtered = Boolean(q) || status !== 'all';

  // If the current page became empty (e.g. after deleting its last link), step back.
  const pageIsEmpty = Boolean(result && result.items.length === 0 && page > 0 && !query.isFetching);
  useEffect(() => {
    if (pageIsEmpty) update({ page: page - 1 });
  }, [pageIsEmpty]);

  return (
    <section className="mt-10" aria-labelledby="links-heading">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="links-heading" className="text-lg font-semibold text-slate-900 dark:text-white">
          Your links {result && <span className="ml-1 text-sm font-normal text-slate-500 dark:text-slate-400">({formatNumber(result.totalItems)})</span>}
        </h2>
      </div>

      <div className="mt-4 flex flex-col gap-2 sm:flex-row">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" aria-hidden />
          <Input type="search" placeholder="Search by alias, URL or title" className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Search links" />
        </div>
        <div className="flex gap-2">
          <Select aria-label="Filter by status" value={status} onChange={(e) => update({ status: e.target.value, page: 0 })} className="sm:w-36">
            <option value="all">All statuses</option>
            <option value="active">Active</option>
            <option value="expired">Expired</option>
            <option value="disabled">Paused</option>
          </Select>
          <Select aria-label="Sort links" value={sort} onChange={(e) => update({ sort: e.target.value, page: 0 })} className="sm:w-44">
            <option value="newest">Newest first</option>
            <option value="oldest">Oldest first</option>
            <option value="clicks">Most clicks</option>
            <option value="recent">Recently clicked</option>
            <option value="alias">Alias A–Z</option>
          </Select>
        </div>
      </div>

      <Card className={cn('mt-4 overflow-hidden transition-opacity', query.isFetching && result && 'opacity-70')}>
        {query.isError ? (
          <div className="p-5">
            <ErrorNotice message={query.error.message} onRetry={() => query.refetch()} />
          </div>
        ) : !result ? (
          <div className="space-y-4 p-5">
            {Array.from({ length: 4 }, (_, i) => (
              <Skeleton key={i} className="h-10 w-full" />
            ))}
          </div>
        ) : result.items.length === 0 ? (
          <EmptyLinks filtered={filtered} onCreate={onCreate} onClear={() => { setSearch(''); update({ q: null, status: null, page: 0 }); }} />
        ) : (
          <>
            <table className="hidden w-full text-sm md:table">
              <caption className="sr-only">Your short links</caption>
              <thead className="border-b border-slate-200 bg-slate-50/70 text-left text-xs text-slate-500 dark:border-slate-800 dark:bg-slate-800/40 dark:text-slate-400">
                <tr>
                  <th scope="col" className="px-5 py-3 font-medium">Link</th>
                  <th scope="col" className="px-3 py-3 font-medium">Status</th>
                  <th scope="col" className="px-3 py-3 text-right font-medium">Clicks</th>
                  <th scope="col" className="px-3 py-3 font-medium">Created</th>
                  <th scope="col" className="px-5 py-3 text-right font-medium">
                    <span className="sr-only">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {result.items.map((link) => (
                  <tr key={link.id} className="group hover:bg-slate-50/60 dark:hover:bg-slate-800/30">
                    <td className="max-w-0 px-5 py-3">
                      <LinkIdentity link={link} />
                    </td>
                    <td className="px-3 py-3">
                      <StatusBadge status={link.status} />
                      {link.passwordProtected && <LockKeyhole className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-label="Password protected" role="img" />}
                    </td>
                    <td className="px-3 py-3 text-right font-medium tabular-nums">{formatNumber(link.clickCount)}</td>
                    <td className="px-3 py-3 whitespace-nowrap text-slate-500 dark:text-slate-400" title={new Date(link.createdAt).toLocaleString()}>
                      {formatDate(link.createdAt)}
                    </td>
                    <td className="px-5 py-3">
                      <div className="flex justify-end">
                        <LinkActions link={link} />
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <ul className="divide-y divide-slate-100 md:hidden dark:divide-slate-800">
              {result.items.map((link) => (
                <li key={link.id} className="space-y-3 p-4">
                  <LinkIdentity link={link} />
                  <div className="flex items-center gap-3 text-xs text-slate-500 dark:text-slate-400">
                    <StatusBadge status={link.status} />
                    {link.passwordProtected && <LockKeyhole className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-label="Password protected" role="img" />}
                    <span>
                      <span className="font-medium text-slate-900 dark:text-white">{formatNumber(link.clickCount)}</span> clicks
                    </span>
                    <span>{formatDate(link.createdAt)}</span>
                  </div>
                  <div className="-ml-2">
                    <LinkActions link={link} />
                  </div>
                </li>
              ))}
            </ul>

            <div className="flex items-center justify-between gap-3 border-t border-slate-200 px-5 py-3 text-sm text-slate-500 dark:border-slate-800 dark:text-slate-400">
              <span>
                {formatNumber(result.page * result.size + 1)}–{formatNumber(result.page * result.size + result.items.length)} of {formatNumber(result.totalItems)}
              </span>
              <div className="flex gap-2">
                <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => update({ page: page - 1 })}>
                  <ChevronLeft className="h-4 w-4" aria-hidden /> Previous
                </Button>
                <Button variant="secondary" size="sm" disabled={page + 1 >= result.totalPages} onClick={() => update({ page: page + 1 })}>
                  Next <ChevronRight className="h-4 w-4" aria-hidden />
                </Button>
              </div>
            </div>
          </>
        )}
      </Card>
    </section>
  );
}

function LinkIdentity({ link }: { link: Link }) {
  return (
    <div className="min-w-0">
      <div className="flex min-w-0 items-center gap-2">
        <RouterLink to={`/links/${link.id}`} className="truncate font-mono font-medium text-slate-900 hover:text-emerald-700 dark:text-white dark:hover:text-emerald-400">
          {displayUrl(link.shortUrl)}
        </RouterLink>
        {link.title && <span className="hidden truncate text-xs text-slate-500 lg:inline dark:text-slate-400">· {link.title}</span>}
      </div>
      <div className="mt-0.5 flex min-w-0 items-center gap-1.5 text-xs text-slate-500 dark:text-slate-400">
        <span className="truncate" title={link.originalUrl}>
          {link.originalUrl}
        </span>
        {link.lastClickedAt && <span className="hidden shrink-0 xl:inline">· last click {timeAgo(link.lastClickedAt)}</span>}
      </div>
    </div>
  );
}

function EmptyLinks({ filtered, onCreate, onClear }: { filtered: boolean; onCreate: () => void; onClear: () => void }) {
  return (
    <div className="flex flex-col items-center px-6 py-16 text-center">
      <span className="inline-flex h-12 w-12 items-center justify-center rounded-2xl bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-400">
        {filtered ? <Search className="h-5 w-5" /> : <Link2 className="h-5 w-5" />}
      </span>
      <h3 className="mt-4 font-semibold text-slate-900 dark:text-white">{filtered ? 'No links match your filters' : 'No links yet'}</h3>
      <p className="mt-1 max-w-sm text-sm text-slate-500 dark:text-slate-400">
        {filtered ? 'Try a different search term or status.' : 'Create your first short link to start collecting click analytics.'}
      </p>
      <div className="mt-6">
        {filtered ? (
          <Button variant="secondary" onClick={onClear}>
            Clear filters
          </Button>
        ) : (
          <Button onClick={onCreate}>
            <Plus className="h-4 w-4" /> Create a link
          </Button>
        )}
      </div>
    </div>
  );
}
