import { useState, type FormEvent } from 'react';
import { Link as RouterLink } from 'react-router';
import { useMutation } from '@tanstack/react-query';
import { ArrowRight, BarChart3, CalendarClock, ExternalLink, Link2, Lock } from 'lucide-react';
import { Button, Input } from './ui';
import { CopyButton } from './CopyButton';
import { QrDownloads, QrImage } from './QrPanel';
import { ApiError, linksApi } from '../lib/api';
import { aliasError, displayUrl, normalizeUrl } from '../lib/url';
import { formatDateTime, fromDateTimeLocal } from '../lib/format';
import type { Link, User } from '../lib/types';

export function ShortenForm({ user }: { user: User | null }) {
  const [url, setUrl] = useState('');
  const [alias, setAlias] = useState('');
  const [expires, setExpires] = useState('');
  const [showOptions, setShowOptions] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<Link | null>(null);

  const mutation = useMutation({
    mutationFn: linksApi.create,
    onSuccess: (link) => {
      setResult(link);
      setUrl('');
      setAlias('');
      setExpires('');
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Something went wrong. Please try again.'),
  });

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    const checked = normalizeUrl(url);
    if (!checked.ok) return setError(checked.error);
    const aliasProblem = aliasError(alias.trim());
    if (aliasProblem) return setError(aliasProblem);
    const expiresAt = fromDateTimeLocal(expires);
    if (expiresAt && new Date(expiresAt) <= new Date()) return setError('The expiration time must be in the future.');
    mutation.mutate({ url: checked.url, alias: alias.trim() || undefined, expiresAt });
  };

  return (
    <div className="w-full">
      <form onSubmit={submit} noValidate aria-label="Shorten a URL" className="rounded-2xl border border-slate-200 bg-white p-2 shadow-xl shadow-slate-900/5 dark:border-slate-800 dark:bg-slate-900 dark:shadow-black/20">
        <div className="flex flex-col gap-2 sm:flex-row">
          <label htmlFor="shorten-url" className="sr-only">
            Long URL
          </label>
          <div className="relative flex-1">
            <Link2 className="pointer-events-none absolute top-1/2 left-3.5 h-5 w-5 -translate-y-1/2 text-slate-400" aria-hidden />
            <Input
              id="shorten-url"
              type="url"
              inputMode="url"
              autoComplete="off"
              spellCheck={false}
              placeholder="Paste a long URL to shorten"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              invalid={Boolean(error)}
              aria-describedby={error ? 'shorten-error' : undefined}
              className="h-12 border-transparent pl-11 text-base shadow-none focus:border-emerald-500 dark:border-transparent"
            />
          </div>
          <Button type="submit" size="lg" loading={mutation.isPending} className="sm:w-auto">
            {mutation.isPending ? 'Shortening…' : 'Shorten'}
            {!mutation.isPending && <ArrowRight className="h-4 w-4" aria-hidden />}
          </Button>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 px-2 pt-2 pb-1">
          <button
            type="button"
            onClick={() => setShowOptions((v) => !v)}
            aria-expanded={showOptions}
            aria-controls="shorten-options"
            className="text-xs font-medium text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white"
          >
            {showOptions ? 'Hide options' : 'Custom alias & expiration'}
          </button>
          <span className="text-xs text-slate-500 dark:text-slate-400">Free · No account required</span>
        </div>

        {showOptions && (
          <div id="shorten-options" className="grid animate-fade-in gap-3 border-t border-slate-100 px-2 pt-3 pb-2 sm:grid-cols-2 dark:border-slate-800">
            <div>
              <label htmlFor="shorten-alias" className="mb-1 flex items-center gap-1.5 text-xs font-medium text-slate-600 dark:text-slate-300">
                Custom alias {!user && <Lock className="h-3 w-3" aria-hidden />}
              </label>
              <Input
                id="shorten-alias"
                placeholder={user ? 'spring-sale' : 'Sign in to choose an alias'}
                disabled={!user}
                value={alias}
                maxLength={32}
                className="font-mono"
                onChange={(e) => setAlias(e.target.value.replace(/\s/g, ''))}
              />
            </div>
            <div>
              <label htmlFor="shorten-expires" className="mb-1 flex items-center gap-1.5 text-xs font-medium text-slate-600 dark:text-slate-300">
                <CalendarClock className="h-3 w-3" aria-hidden /> Expires (optional)
              </label>
              <Input id="shorten-expires" type="datetime-local" value={expires} onChange={(e) => setExpires(e.target.value)} />
            </div>
          </div>
        )}
      </form>

      {error && (
        <p id="shorten-error" role="alert" className="mt-3 rounded-lg bg-red-50 px-3 py-2 text-sm font-medium text-red-700 dark:bg-red-500/10 dark:text-red-300">
          {error}
        </p>
      )}

      {result && <ShortenResult link={result} signedIn={Boolean(user)} />}
    </div>
  );
}

function ShortenResult({ link, signedIn }: { link: Link; signedIn: boolean }) {
  return (
    <section aria-live="polite" aria-label="Your short link" className="mt-4 grid animate-rise gap-5 rounded-2xl border border-emerald-200 bg-emerald-50/60 p-5 text-left sm:grid-cols-[1fr_auto] dark:border-emerald-500/30 dark:bg-emerald-500/5">
      <div className="min-w-0 space-y-3">
        <p className="text-xs font-semibold tracking-wide text-emerald-700 uppercase dark:text-emerald-300">Your short link is ready</p>
        <a href={link.shortUrl} target="_blank" rel="noreferrer" className="block truncate font-mono text-xl font-semibold text-slate-900 hover:underline sm:text-2xl dark:text-white" data-testid="short-url">
          {displayUrl(link.shortUrl)}
        </a>
        <p className="truncate text-sm text-slate-500 dark:text-slate-400" title={link.originalUrl}>
          → {link.originalUrl}
        </p>
        {link.expiresAt && <p className="text-xs text-slate-500 dark:text-slate-400">Expires {formatDateTime(link.expiresAt)}</p>}
        <div className="flex flex-wrap gap-2 pt-1">
          <CopyButton text={link.shortUrl} label="Copy link" variant="primary" />
          <a href={link.shortUrl} target="_blank" rel="noreferrer" className="inline-flex h-10 items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 text-sm font-medium shadow-sm hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:hover:bg-slate-800">
            <ExternalLink className="h-4 w-4" aria-hidden /> Open
          </a>
          {signedIn ? (
            <RouterLink to={`/links/${link.id}`} className="inline-flex h-10 items-center gap-2 rounded-lg px-3 text-sm font-medium text-emerald-700 hover:bg-emerald-100 dark:text-emerald-300 dark:hover:bg-emerald-500/10">
              <BarChart3 className="h-4 w-4" aria-hidden /> View analytics
            </RouterLink>
          ) : (
            <RouterLink to="/register" className="inline-flex h-10 items-center gap-2 rounded-lg px-3 text-sm font-medium text-emerald-700 hover:bg-emerald-100 dark:text-emerald-300 dark:hover:bg-emerald-500/10">
              <BarChart3 className="h-4 w-4" aria-hidden /> Track clicks with a free account
            </RouterLink>
          )}
        </div>
      </div>
      <div className="flex w-full flex-col gap-2 sm:w-40">
        <QrImage code={link.code} className="mx-auto w-40" />
        <QrDownloads code={link.code} />
      </div>
    </section>
  );
}
