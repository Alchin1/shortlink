import { Link } from 'react-router';
import { Unlink } from 'lucide-react';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

/** Also shown by the server for unknown, expired or paused short links. */
export default function NotFound() {
  useDocumentTitle('Link unavailable');
  const isShortCode = /^\/[A-Za-z0-9_-]{3,32}$/.test(window.location.pathname);
  return (
    <div className="mx-auto flex max-w-lg flex-col items-center px-4 py-24 text-center sm:py-32">
      <span className="inline-flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-300">
        <Unlink className="h-6 w-6" aria-hidden />
      </span>
      <h1 className="mt-6 text-3xl font-semibold tracking-tight text-slate-900 dark:text-white">
        {isShortCode ? 'This link is unavailable' : 'Page not found'}
      </h1>
      <p className="mt-3 text-slate-600 dark:text-slate-300">
        {isShortCode
          ? 'The short link you followed may have expired, been paused by its owner, been removed, or never existed. Check that it was typed correctly.'
          : 'The page you’re looking for doesn’t exist or has moved.'}
      </p>
      <div className="mt-8 flex flex-wrap justify-center gap-3">
        <Link to="/" className="inline-flex h-10 items-center rounded-lg bg-slate-900 px-4 text-sm font-medium text-white hover:bg-slate-800 dark:bg-white dark:text-slate-900">
          Go to Shortlink
        </Link>
        <Link to="/register" className="inline-flex h-10 items-center rounded-lg border border-slate-200 px-4 text-sm font-medium hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800">
          Create your own short links
        </Link>
      </div>
    </div>
  );
}
