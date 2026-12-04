import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, MailCheck, XCircle } from 'lucide-react';
import { Button, Field, Input, Spinner } from '../components/ui';
import { AuthShell, PasswordInput } from './AuthPages';
import { ApiError, authApi } from '../lib/api';
import { ME_KEY } from '../hooks/useAuth';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

const linkClass = 'font-medium text-emerald-700 hover:underline dark:text-emerald-400';

function FormError({ message }: { message?: string }) {
  if (!message) return null;
  return (
    <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-500/10 dark:text-red-300">
      {message}
    </p>
  );
}

export function ForgotPasswordPage() {
  useDocumentTitle('Reset your password');
  const [email, setEmail] = useState('');
  const [error, setError] = useState<string>();
  const mutation = useMutation({
    mutationFn: () => authApi.forgotPassword(email.trim()),
    onError: (e) => setError(e instanceof ApiError ? e.message : 'Something went wrong. Please try again.'),
  });

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
      setError('Please enter a valid email address.');
      return;
    }
    setError(undefined);
    mutation.mutate();
  };

  if (mutation.isSuccess) {
    return (
      <AuthShell title="Check your inbox" subtitle={<>If an account exists for <strong>{email.trim()}</strong>, we’ve sent a link to reset its password.</>}>
        <div className="flex items-start gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-200">
          <MailCheck className="mt-0.5 h-5 w-5 shrink-0" aria-hidden />
          <p>The link is valid for one hour. Don’t see it? Check your spam folder, or try again in a minute.</p>
        </div>
        <p className="mt-6 text-sm">
          <Link to="/login" className={linkClass}>
            Back to sign in
          </Link>
        </p>
      </AuthShell>
    );
  }

  return (
    <AuthShell title="Forgot your password?" subtitle="Enter your account’s email and we’ll send you a link to choose a new one.">
      <form onSubmit={submit} noValidate className="space-y-4">
        <Field label="Email" htmlFor="forgot-email">
          <Input id="forgot-email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} invalid={Boolean(error)} autoFocus required />
        </Field>
        <FormError message={error} />
        <Button type="submit" className="w-full" size="lg" loading={mutation.isPending}>
          Send reset link
        </Button>
        <p className="text-center text-sm">
          <Link to="/login" className={linkClass}>
            Back to sign in
          </Link>
        </p>
      </form>
    </AuthShell>
  );
}

export function ResetPasswordPage() {
  useDocumentTitle('Choose a new password');
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string>();
  const mutation = useMutation({
    mutationFn: () => authApi.resetPassword(token, password),
    onError: (e) => setError(e instanceof ApiError ? e.message : 'Something went wrong. Please try again.'),
  });

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (password.length < 8) return setError('Use at least 8 characters.');
    if (!/\p{L}/u.test(password) || !/\d/.test(password)) return setError('Include at least one letter and one number.');
    setError(undefined);
    mutation.mutate();
  };

  if (!token) {
    return (
      <AuthShell title="This reset link is incomplete" subtitle="Open the link from the email again, or request a new one.">
        <Link to="/forgot-password" className={linkClass}>
          Request a new link
        </Link>
      </AuthShell>
    );
  }

  if (mutation.isSuccess) {
    return (
      <AuthShell title="Password updated" subtitle="You’ve been signed out everywhere. Sign in with your new password.">
        <Link to="/login" className="inline-flex h-11 w-full items-center justify-center rounded-lg bg-slate-900 text-sm font-medium text-white hover:bg-slate-800 dark:bg-white dark:text-slate-900">
          Sign in
        </Link>
      </AuthShell>
    );
  }

  return (
    <AuthShell title="Choose a new password" subtitle="At least 8 characters, including a letter and a number.">
      <form onSubmit={submit} noValidate className="space-y-4">
        <Field label="New password" htmlFor="reset-password">
          <PasswordInput id="reset-password" autoComplete="new-password" value={password} onChange={setPassword} invalid={Boolean(error)} />
        </Field>
        <FormError message={error} />
        {error && /invalid or has expired/.test(error) && (
          <p className="text-sm">
            <Link to="/forgot-password" className={linkClass}>
              Request a new link
            </Link>
          </p>
        )}
        <Button type="submit" className="w-full" size="lg" loading={mutation.isPending}>
          Update password
        </Button>
      </form>
    </AuthShell>
  );
}

export function VerifyEmailPage() {
  useDocumentTitle('Confirm your email');
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: () => authApi.verifyEmail(token),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ME_KEY }),
  });
  const started = useRef(false);
  const { mutate } = mutation;
  useEffect(() => {
    // Verify once on load (guards against React's double effect in development).
    if (token && !started.current) {
      started.current = true;
      mutate();
    }
  }, [token, mutate]);

  const success = mutation.isSuccess;
  const failed = !token || mutation.isError;
  return (
    <div className="mx-auto flex max-w-md flex-col items-center px-4 py-24 text-center" aria-live="polite">
      {success ? (
        <CheckCircle2 className="h-12 w-12 text-emerald-600" aria-hidden />
      ) : failed ? (
        <XCircle className="h-12 w-12 text-red-500" aria-hidden />
      ) : (
        <Spinner className="h-10 w-10" label="Confirming your email" />
      )}
      <h1 className="mt-6 text-2xl font-semibold tracking-tight text-slate-900 dark:text-white">
        {success ? 'Email confirmed' : failed ? 'We couldn’t confirm your email' : 'Confirming your email…'}
      </h1>
      <p className="mt-3 text-slate-600 dark:text-slate-300">
        {success
          ? 'Thanks! Your email address is verified.'
          : failed
            ? (mutation.error instanceof ApiError && mutation.error.message) || 'This link is incomplete. Open the link from the email again.'
            : 'This only takes a moment.'}
      </p>
      {(success || failed) && (
        <Link to="/dashboard" className="mt-8 inline-flex h-10 items-center rounded-lg bg-slate-900 px-4 text-sm font-medium text-white hover:bg-slate-800 dark:bg-white dark:text-slate-900">
          Go to dashboard
        </Link>
      )}
    </div>
  );
}
