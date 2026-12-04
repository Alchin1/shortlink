import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router';
import { LockKeyhole } from 'lucide-react';
import { Button, Card, Field, Input } from '../components/ui';
import { ApiError, unlockApi } from '../lib/api';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

/** Shown when a visitor opens a password-protected short link. */
export default function Unlock() {
  useDocumentTitle('Password required');
  const { code = '' } = useParams();
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [unavailable, setUnavailable] = useState(false);
  const [pending, setPending] = useState(false);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (!password) {
      setError('Enter the password you were given.');
      return;
    }
    setPending(true);
    setError(null);
    try {
      const { url } = await unlockApi.unlock(code, password, document.referrer);
      window.location.replace(url);
    } catch (e) {
      setPending(false);
      if (e instanceof ApiError && (e.status === 404 || e.status === 410)) setUnavailable(true);
      else if (e instanceof ApiError && e.status === 401) setError('Incorrect password. Please try again.');
      else setError(e instanceof ApiError ? e.message : 'Something went wrong. Please try again.');
    }
  };

  if (unavailable) {
    return (
      <div className="mx-auto max-w-md px-4 py-24 text-center">
        <h1 className="text-2xl font-semibold text-slate-900 dark:text-white">This link is unavailable</h1>
        <p className="mt-3 text-slate-600 dark:text-slate-300">It may have expired, been paused or been removed.</p>
        <Link to="/" className="mt-6 inline-block font-medium text-emerald-700 hover:underline dark:text-emerald-400">
          Go to Shortlink
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-md px-4 py-16 sm:py-24">
      <Card className="p-6 sm:p-8">
        <span className="inline-flex h-12 w-12 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-400">
          <LockKeyhole className="h-6 w-6" aria-hidden />
        </span>
        <h1 className="mt-5 text-2xl font-semibold tracking-tight text-slate-900 dark:text-white">This link is password protected</h1>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
          Enter the password the owner shared with you to continue to <span className="font-mono">/{code}</span>.
        </p>
        <form onSubmit={submit} noValidate className="mt-6 space-y-4">
          <Field label="Password" htmlFor="unlock-password" error={error ?? undefined}>
            <Input
              id="unlock-password"
              type="password"
              autoComplete="off"
              autoFocus
              value={password}
              maxLength={72}
              invalid={Boolean(error)}
              aria-describedby={error ? 'unlock-password-error' : undefined}
              onChange={(e) => setPassword(e.target.value)}
            />
          </Field>
          <Button type="submit" className="w-full" loading={pending}>
            Continue
          </Button>
        </form>
      </Card>
    </div>
  );
}
