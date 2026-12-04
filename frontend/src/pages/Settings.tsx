import { useState, type FormEvent } from 'react';
import { useMutation } from '@tanstack/react-query';
import { AlertTriangle } from 'lucide-react';
import { toast } from 'sonner';
import { Button, Card, Field, Input } from '../components/ui';
import { Dialog } from '../components/Dialog';
import { ThemeToggle } from '../components/ThemeToggle';
import { ApiError, authApi } from '../lib/api';
import { useAuth } from '../hooks/useAuth';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { formatDate } from '../lib/format';

export default function Settings() {
  useDocumentTitle('Settings');
  const { user } = useAuth();
  const [deleting, setDeleting] = useState(false);
  if (!user) return null;
  const origin = window.location.origin;

  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6">
      <h1 className="text-2xl font-semibold tracking-tight text-slate-900 sm:text-3xl dark:text-white">Settings</h1>

      <Card className="mt-8 divide-y divide-slate-100 dark:divide-slate-800">
        <section className="p-6">
          <h2 className="font-semibold text-slate-900 dark:text-white">Profile</h2>
          <dl className="mt-4 grid gap-4 text-sm sm:grid-cols-3">
            <div>
              <dt className="text-slate-500 dark:text-slate-400">Name</dt>
              <dd className="mt-1 font-medium">{user.name}</dd>
            </div>
            <div>
              <dt className="text-slate-500 dark:text-slate-400">Email</dt>
              <dd className="mt-1 font-medium break-all">{user.email}</dd>
            </div>
            <div>
              <dt className="text-slate-500 dark:text-slate-400">Member since</dt>
              <dd className="mt-1 font-medium">{formatDate(user.createdAt)}</dd>
            </div>
          </dl>
        </section>
        <ChangePasswordSection />
        <section className="flex flex-wrap items-center justify-between gap-4 p-6">
          <div>
            <h2 className="font-semibold text-slate-900 dark:text-white">Appearance</h2>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Light, dark, or follow your system setting.</p>
          </div>
          <ThemeToggle />
        </section>
        <section className="p-6">
          <h2 className="font-semibold text-slate-900 dark:text-white">API access</h2>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Automate link creation with the REST API. Exchange your credentials for a bearer token, then call any endpoint in the{' '}
            <a href="/api/docs" className="font-medium text-emerald-700 hover:underline dark:text-emerald-400">
              API reference
            </a>
            .
          </p>
          <pre className="mt-4 overflow-x-auto rounded-xl bg-slate-950 p-4 font-mono text-xs leading-relaxed text-slate-200">
            {`curl -X POST ${origin}/api/auth/token \\
  -H "Content-Type: application/json" \\
  -d '{"email":"${user.email}","password":"…"}'

curl -X POST ${origin}/api/links \\
  -H "Authorization: Bearer <accessToken>" \\
  -H "Content-Type: application/json" \\
  -d '{"url":"https://example.com","alias":"my-link"}'`}
          </pre>
        </section>
      </Card>

      <Card className="mt-6 border-red-200 dark:border-red-500/30">
        <section className="flex flex-wrap items-center justify-between gap-4 p-6">
          <div>
            <h2 className="font-semibold text-red-700 dark:text-red-400">Delete account</h2>
            <p className="mt-1 max-w-md text-sm text-slate-500 dark:text-slate-400">
              Permanently deletes your account, all of your short links and their analytics. Your links stop working immediately.
            </p>
          </div>
          <Button variant="danger" onClick={() => setDeleting(true)}>
            Delete account
          </Button>
        </section>
      </Card>

      <DeleteAccountDialog open={deleting} onClose={() => setDeleting(false)} />
    </div>
  );
}

function passwordProblem(password: string): string | null {
  if (password.length < 8) return 'Use at least 8 characters.';
  if (!/\p{L}/u.test(password) || !/\d/.test(password)) return 'Include at least one letter and one number.';
  return null;
}

function ChangePasswordSection() {
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [errors, setErrors] = useState<{ current?: string; next?: string; form?: string }>({});
  const mutation = useMutation({
    mutationFn: () => authApi.changePassword(current, next),
    onSuccess: () => {
      setCurrent('');
      setNext('');
      setErrors({});
      toast.success('Password changed. Other devices have been signed out.');
    },
    onError: (error) => {
      const message = error instanceof ApiError ? error.message : 'Something went wrong. Please try again.';
      if (/current password/i.test(message)) setErrors({ current: message });
      else setErrors({ next: message });
    },
  });
  const submit = (event: FormEvent) => {
    event.preventDefault();
    const problems = { current: current ? undefined : 'Enter your current password.', next: passwordProblem(next) ?? undefined };
    setErrors(problems);
    if (!problems.current && !problems.next) mutation.mutate();
  };
  return (
    <section className="p-6">
      <h2 className="font-semibold text-slate-900 dark:text-white">Password</h2>
      <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Changing your password signs you out on all other devices and revokes API tokens.</p>
      <form onSubmit={submit} noValidate className="mt-4 grid gap-4 sm:grid-cols-2">
        <Field label="Current password" htmlFor="current-password" error={errors.current}>
          <Input
            id="current-password"
            type="password"
            autoComplete="current-password"
            value={current}
            onChange={(e) => setCurrent(e.target.value)}
            invalid={Boolean(errors.current)}
          />
        </Field>
        <Field label="New password" htmlFor="new-password" error={errors.next} hint={errors.next ? undefined : 'At least 8 characters with a letter and a number.'}>
          <Input
            id="new-password"
            type="password"
            autoComplete="new-password"
            maxLength={72}
            value={next}
            onChange={(e) => setNext(e.target.value)}
            invalid={Boolean(errors.next)}
          />
        </Field>
        <div className="sm:col-span-2">
          <Button type="submit" variant="secondary" loading={mutation.isPending}>
            Change password
          </Button>
        </div>
      </form>
    </section>
  );
}

function DeleteAccountDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const mutation = useMutation({
    mutationFn: () => authApi.deleteAccount(password),
    onSuccess: () => {
      // A full page load guarantees no signed-in data remains in memory.
      window.location.replace('/');
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Something went wrong.'),
  });
  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (!password) return setError('Please enter your password.');
    setError(null);
    mutation.mutate();
  };
  return (
    <Dialog open={open} onClose={() => { setPassword(''); setError(null); onClose(); }} title="Delete your account?" size="sm">
      <form onSubmit={submit} className="space-y-4">
        <p className="flex gap-2 rounded-lg bg-red-50 p-3 text-sm text-red-800 dark:bg-red-500/10 dark:text-red-200">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden /> This permanently deletes all of your links and analytics. It cannot be undone.
        </p>
        <Field label="Confirm with your password" htmlFor="delete-password" error={error}>
          <Input id="delete-password" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} invalid={Boolean(error)} />
        </Field>
        <div className="flex justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
            Cancel
          </Button>
          <Button type="submit" variant="danger" loading={mutation.isPending}>
            Delete everything
          </Button>
        </div>
      </form>
    </Dialog>
  );
}
