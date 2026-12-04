import { useEffect, useState } from 'react';
import { RouteAnnouncer } from './RouteAnnouncer';
import { applyPageMeta } from '../lib/pageMeta';
import { Link, NavLink, Outlet, useLocation } from 'react-router';
import { LayoutDashboard, LogOut, Menu, Settings, X } from 'lucide-react';
import { toast } from 'sonner';
import { Logo } from './Logo';
import { ThemeToggle } from './ThemeToggle';
import { Button } from './ui';
import { useAuth } from '../hooks/useAuth';
import { authApi } from '../lib/api';
import { cn } from '../lib/cn';

const publicLinks = [
  { to: '/#features', label: 'Features' },
  { to: '/about', label: 'About' },
  { to: '/api/docs', label: 'API', external: true },
];

function useSignOut() {
  return async () => {
    try {
      await authApi.logout();
    } catch {
      toast.error('Could not reach the server; your session will end when it expires.');
    }
    // A full page load guarantees no signed-in data remains in memory.
    window.location.assign('/');
  };
}

function Initials({ name }: { name: string }) {
  const initials = name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]!.toUpperCase())
    .join('');
  return (
    <span aria-hidden className="inline-flex h-8 w-8 items-center justify-center rounded-full bg-emerald-100 text-xs font-semibold text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-200">
      {initials || '?'}
    </span>
  );
}

export function Navbar() {
  const { user, isLoading } = useAuth();
  const [open, setOpen] = useState(false);
  const location = useLocation();
  const signOut = useSignOut();

  useEffect(() => setOpen(false), [location.pathname, location.hash]);

  const navClass = ({ isActive }: { isActive: boolean }) =>
    cn(
      'rounded-lg px-3 py-2 text-sm font-medium transition-colors',
      isActive ? 'text-slate-900 dark:text-white' : 'text-slate-600 hover:text-slate-900 dark:text-slate-300 dark:hover:text-white',
    );

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/70 bg-white/80 backdrop-blur-md dark:border-slate-800/70 dark:bg-slate-950/80">
      <nav className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6" aria-label="Main">
        <div className="flex items-center gap-8">
          <Logo />
          <div className="hidden items-center gap-1 md:flex">
            {user && (
              <NavLink to="/dashboard" className={navClass}>
                Dashboard
              </NavLink>
            )}
            {publicLinks.map((link) =>
              link.external ? (
                <a key={link.to} href={link.to} className={navClass({ isActive: false })}>
                  {link.label}
                </a>
              ) : (
                <NavLink key={link.to} to={link.to} className={({ isActive }) => navClass({ isActive: isActive && !link.to.includes('#') })}>
                  {link.label}
                </NavLink>
              ),
            )}
          </div>
        </div>

        <div className="hidden items-center gap-3 md:flex">
          <ThemeToggle />
          {isLoading ? (
            <div className="h-9 w-40" />
          ) : user ? (
            <div className="flex items-center gap-2">
              <Link to="/settings" className="flex items-center gap-2 rounded-lg px-2 py-1 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800" title="Account settings">
                <Initials name={user.name} />
                <span className="max-w-32 truncate">{user.name}</span>
              </Link>
              <Button variant="ghost" size="icon" onClick={signOut} aria-label="Sign out" title="Sign out">
                <LogOut className="h-4 w-4" />
              </Button>
            </div>
          ) : (
            <>
              <Link to="/login" className="rounded-lg px-3 py-2 text-sm font-medium text-slate-700 hover:text-slate-900 dark:text-slate-200 dark:hover:text-white">
                Sign in
              </Link>
              <Link to="/register" className="inline-flex h-9 items-center rounded-lg bg-slate-900 px-4 text-sm font-medium text-white hover:bg-slate-800 dark:bg-white dark:text-slate-900 dark:hover:bg-slate-200">
                Get started free
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="inline-flex h-10 w-10 items-center justify-center rounded-lg text-slate-700 hover:bg-slate-100 md:hidden dark:text-slate-200 dark:hover:bg-slate-800"
          aria-expanded={open}
          aria-controls="mobile-menu"
          aria-label={open ? 'Close menu' : 'Open menu'}
          onClick={() => setOpen((v) => !v)}
        >
          {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </nav>

      {open && (
        <div id="mobile-menu" className="animate-fade-in border-t border-slate-200 bg-white px-4 pt-2 pb-4 md:hidden dark:border-slate-800 dark:bg-slate-950">
          <div className="flex flex-col">
            {user && (
              <>
                <Link to="/dashboard" className="flex items-center gap-2 rounded-lg px-3 py-2.5 font-medium hover:bg-slate-100 dark:hover:bg-slate-800">
                  <LayoutDashboard className="h-4 w-4" /> Dashboard
                </Link>
                <Link to="/settings" className="flex items-center gap-2 rounded-lg px-3 py-2.5 font-medium hover:bg-slate-100 dark:hover:bg-slate-800">
                  <Settings className="h-4 w-4" /> Settings
                </Link>
              </>
            )}
            {publicLinks.map((link) =>
              link.external ? (
                <a key={link.to} href={link.to} className="rounded-lg px-3 py-2.5 font-medium hover:bg-slate-100 dark:hover:bg-slate-800">
                  {link.label}
                </a>
              ) : (
                <Link key={link.to} to={link.to} className="rounded-lg px-3 py-2.5 font-medium hover:bg-slate-100 dark:hover:bg-slate-800">
                  {link.label}
                </Link>
              ),
            )}
          </div>
          <div className="mt-3 flex items-center justify-between border-t border-slate-200 pt-4 dark:border-slate-800">
            <ThemeToggle />
            {user ? (
              <Button variant="secondary" size="sm" onClick={signOut}>
                <LogOut className="h-4 w-4" /> Sign out
              </Button>
            ) : (
              <div className="flex gap-2">
                <Link to="/login" className="inline-flex h-9 items-center rounded-lg border border-slate-200 px-3 text-sm font-medium dark:border-slate-700">
                  Sign in
                </Link>
                <Link to="/register" className="inline-flex h-9 items-center rounded-lg bg-slate-900 px-3 text-sm font-medium text-white dark:bg-white dark:text-slate-900">
                  Get started
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
}

export function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-950">
      <div className="mx-auto grid max-w-6xl gap-10 px-4 py-12 sm:px-6 md:grid-cols-[1.4fr_1fr_1fr_1fr]">
        <div className="space-y-3">
          <Logo />
          <p className="max-w-xs text-sm leading-relaxed text-slate-500 dark:text-slate-400">
            Short links, QR codes and privacy-friendly click analytics.
          </p>
        </div>
        <FooterColumn
          title="Product"
          links={[
            { to: '/#features', label: 'Features' },
            { to: '/register', label: 'Create account' },
            { to: '/dashboard', label: 'Dashboard' },
          ]}
        />
        <FooterColumn
          title="Developers"
          links={[
            { href: '/api/docs', label: 'API reference' },
            { href: 'https://github.com/Alchin1/shortlink', label: 'Source code' },
          ]}
        />
        <FooterColumn
          title="Company"
          links={[
            { to: '/about', label: 'About' },
            { to: '/privacy', label: 'Privacy Policy' },
            { to: '/terms', label: 'Terms of Service' },
          ]}
        />
      </div>
      <div className="border-t border-slate-200 dark:border-slate-800">
        <div className="mx-auto max-w-6xl px-4 py-6 text-sm text-slate-500 sm:px-6 dark:text-slate-400">
          © 2026 Shortlink. Created by Alchin Daryabarijavad.
        </div>
      </div>
    </footer>
  );
}

function FooterColumn({ title, links }: { title: string; links: { to?: string; href?: string; label: string }[] }) {
  return (
    <div>
      <h3 className="text-sm font-semibold text-slate-900 dark:text-white">{title}</h3>
      <ul className="mt-3 space-y-2">
        {links.map((link) => (
          <li key={link.label}>
            {link.to ? (
              <Link to={link.to} className="text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white">
                {link.label}
              </Link>
            ) : (
              <a href={link.href} className="text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white" {...(link.href?.startsWith('http') ? { target: '_blank', rel: 'noreferrer' } : {})}>
                {link.label}
              </a>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

export function Layout() {
  const location = useLocation();
  useEffect(() => applyPageMeta(location.pathname), [location.pathname]);
  useEffect(() => {
    if (location.hash) {
      document.getElementById(location.hash.slice(1))?.scrollIntoView({ behavior: 'smooth' });
    } else {
      window.scrollTo(0, 0);
    }
  }, [location.pathname, location.hash]);

  return (
    <div className="flex min-h-dvh flex-col">
      <a
        href="#main"
        onClick={(event) => {
          // Move focus without changing the URL (the router would treat the hash as navigation).
          event.preventDefault();
          document.getElementById('main')?.focus();
        }}
        className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:rounded-lg focus:bg-white focus:px-3 focus:py-2 focus:text-slate-900 focus:shadow focus:ring-2 focus:ring-emerald-600"
      >
        Skip to content
      </a>
      <Navbar />
      <main id="main" tabIndex={-1} className="flex-1 focus:outline-none">
        <Outlet />
      </main>
      <RouteAnnouncer />
      <Footer />
    </div>
  );
}
