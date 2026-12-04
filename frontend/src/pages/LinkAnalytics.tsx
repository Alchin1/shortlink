import { Link as RouterLink, useNavigate, useParams, useSearchParams } from 'react-router';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { ArrowLeft, CalendarClock, AppWindow, Globe, Monitor, MousePointerClick, Smartphone, Users, Clock, LockKeyhole, Download } from 'lucide-react';
import { Card, ErrorNotice, Skeleton, StatusBadge } from '../components/ui';
import { StatTile } from '../components/StatTile';
import { ClicksChart } from '../components/ClicksChart';
import { BreakdownList } from '../components/BreakdownList';
import { LinkActions } from '../components/LinkActions';
import { RangePicker } from './Dashboard';
import { analyticsCsvUrl, ApiError, linksApi } from '../lib/api';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { displayUrl } from '../lib/url';
import { formatCompact, formatDateTime, formatNumber, timeAgo } from '../lib/format';

export default function LinkAnalytics() {
  const { id } = useParams();
  const linkId = Number(id);
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const days = [7, 30, 90].includes(Number(params.get('days'))) ? Number(params.get('days')) : 30;

  const query = useQuery({
    queryKey: ['analytics', linkId, days],
    queryFn: () => linksApi.analytics(linkId, days),
    enabled: Number.isFinite(linkId),
    placeholderData: keepPreviousData,
  });
  const data = query.data;
  const link = data?.link;
  useDocumentTitle(link ? `/${link.code} analytics` : 'Link analytics');

  if (query.error instanceof ApiError && query.error.status === 404) {
    return (
      <div className="mx-auto max-w-lg px-4 py-24 text-center">
        <h1 className="text-2xl font-semibold">Link not found</h1>
        <p className="mt-2 text-slate-500 dark:text-slate-400">It may have been deleted, or it belongs to another account.</p>
        <RouterLink to="/dashboard" className="mt-6 inline-flex items-center gap-1 font-medium text-emerald-700 hover:underline dark:text-emerald-400">
          <ArrowLeft className="h-4 w-4" /> Back to dashboard
        </RouterLink>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
      <RouterLink to="/dashboard" className="inline-flex items-center gap-1 text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white">
        <ArrowLeft className="h-4 w-4" aria-hidden /> Dashboard
      </RouterLink>

      {query.isError && (
        <div className="mt-6">
          <ErrorNotice message={query.error.message} onRetry={() => query.refetch()} />
        </div>
      )}

      <Card className="mt-4 p-6">
        {!link ? (
          <div className="space-y-3">
            <Skeleton className="h-7 w-64" />
            <Skeleton className="h-4 w-96 max-w-full" />
          </div>
        ) : (
          <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
            <div className="min-w-0 space-y-2">
              <div className="flex flex-wrap items-center gap-3">
                <h1 className="truncate font-mono text-xl font-semibold text-slate-900 sm:text-2xl dark:text-white">{displayUrl(link.shortUrl)}</h1>
                <StatusBadge status={link.status} />
                {link.passwordProtected && <LockKeyhole className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-label="Password protected" role="img" />}
              </div>
              {link.title && <p className="font-medium text-slate-700 dark:text-slate-200">{link.title}</p>}
              <a href={link.originalUrl} target="_blank" rel="noreferrer" className="block truncate text-sm text-slate-500 hover:underline dark:text-slate-400" title={link.originalUrl}>
                → {link.originalUrl}
              </a>
              <p className="flex flex-wrap gap-x-4 gap-y-1 pt-1 text-xs text-slate-500 dark:text-slate-400">
                <span>Created {formatDateTime(link.createdAt)}</span>
                {link.expiresAt && (
                  <span className="inline-flex items-center gap-1">
                    <CalendarClock className="h-3.5 w-3.5" aria-hidden /> {link.status === 'expired' ? 'Expired' : 'Expires'} {formatDateTime(link.expiresAt)}
                  </span>
                )}
              </p>
            </div>
            <div className="-ml-2 lg:ml-0">
              <LinkActions link={link} showAnalytics={false} onDeleted={() => navigate('/dashboard', { replace: true })} />
            </div>
          </div>
        )}
      </Card>

      <div className="mt-8 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-slate-900 dark:text-white">Performance</h2>
        <div className="flex flex-wrap items-center gap-2">
          {link && (
            <div className="flex items-center gap-1" role="group" aria-label={`Export the last ${days} days as CSV`}>
              <a href={analyticsCsvUrl(link.id, days, 'daily')} download className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-200 px-3 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800">
                <Download className="h-4 w-4" aria-hidden /> Daily CSV
              </a>
              <a href={analyticsCsvUrl(link.id, days, 'clicks')} download className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-200 px-3 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800">
                <Download className="h-4 w-4" aria-hidden /> Clicks CSV
              </a>
            </div>
          )}
          <RangePicker value={days} onChange={(d) => setParams(d === 30 ? {} : { days: String(d) }, { replace: true })} />
        </div>
      </div>

      <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatTile label={`Clicks · ${days} days`} icon={<MousePointerClick className="h-4 w-4" />} loading={!data} value={data && formatCompact(data.clicks)} />
        <StatTile label={`Unique visitors · ${days} days`} icon={<Users className="h-4 w-4" />} loading={!data} value={data && formatCompact(data.visitors)} detail="Counted per day" />
        <StatTile label="All-time clicks" icon={<MousePointerClick className="h-4 w-4" />} loading={!data} value={data && formatNumber(data.totalClicks)} />
        <StatTile
          label="Last click"
          icon={<Clock className="h-4 w-4" />}
          loading={!data}
          value={<span className="text-xl">{link?.lastClickedAt ? timeAgo(link.lastClickedAt) : 'Never'}</span>}
          detail={link?.lastClickedAt ? formatDateTime(link.lastClickedAt) : 'Share your link to get started'}
        />
      </div>

      <Card className="mt-4 p-5">
        <h3 className="mb-4 font-semibold text-slate-900 dark:text-white">Clicks over time</h3>
        {data ? <ClicksChart data={data.series} height={300} /> : <Skeleton className="h-[330px] w-full" />}
      </Card>

      <div className="mt-4 grid gap-4 md:grid-cols-2">
        <BreakdownList title="Referrers" icon={<Globe className="h-4 w-4 text-slate-400" />} items={data?.referrers ?? []} />
        <BreakdownList title="Devices" icon={<Smartphone className="h-4 w-4 text-slate-400" />} items={data?.devices ?? []} />
        <BreakdownList title="Browsers" icon={<AppWindow className="h-4 w-4 text-slate-400" />} items={data?.browsers ?? []} />
        <BreakdownList title="Operating systems" icon={<Monitor className="h-4 w-4 text-slate-400" />} items={data?.operatingSystems ?? []} />
      </div>

      {data && (
        <p className="mt-6 text-xs text-slate-500 dark:text-slate-400">
          Days are shown in your time zone ({data.timezone}). Bots, crawlers and link-preview fetchers are excluded. “Direct” means the visitor’s browser sent no referrer,
          e.g. typed links, apps, email clients and QR scans.
        </p>
      )}
    </div>
  );
}
