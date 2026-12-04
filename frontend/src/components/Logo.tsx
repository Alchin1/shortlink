import { Link } from 'react-router';
import { cn } from '../lib/cn';

export function LogoMark({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" className={cn('h-8 w-8', className)} aria-hidden>
      <rect width="32" height="32" rx="8" className="fill-slate-900 dark:fill-white" />
      <path d="M13.5 18.5l5-5" strokeWidth="2.6" strokeLinecap="round" className="stroke-emerald-400 dark:stroke-emerald-600" />
      <path
        d="M15 10.8l1.6-1.6a4.4 4.4 0 016.2 6.2L21.2 17M17 21.2l-1.6 1.6a4.4 4.4 0 01-6.2-6.2l1.6-1.6"
        fill="none"
        strokeWidth="2.6"
        strokeLinecap="round"
        className="stroke-white dark:stroke-slate-900"
      />
    </svg>
  );
}

export function Logo({ className }: { className?: string }) {
  return (
    <Link to="/" className={cn('inline-flex items-center gap-2.5 rounded-lg', className)} aria-label="Shortlink home">
      <LogoMark />
      <span className="text-[17px] font-semibold tracking-tight text-slate-900 dark:text-white">Shortlink</span>
    </Link>
  );
}
