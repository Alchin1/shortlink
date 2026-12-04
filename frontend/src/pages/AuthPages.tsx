import { useState, type FormEvent, type ReactNode } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { BarChart3, Check, Eye, EyeOff, QrCode, ShieldCheck } from 'lucide-react';
import { toast } from 'sonner';
import { Button, Field, Input } from '../components/ui';
import { LogoMark } from '../components/Logo';
import { safeNext } from '../components/RequireAuth';
import { ApiError, authApi } from '../lib/api';
import { ME_KEY, useAuth } from '../hooks/useAuth';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useConfig } from '../hooks/useConfig';
import { cn } from '../lib/cn';

export function AuthShell({ title, subtitle, children }: { title: string; subtitle: ReactNode; children: ReactNode }) {
  return (
    <div className="mx-auto grid min-h-[calc(100dvh-4rem)] max-w-6xl lg:grid-cols-2">
      <div className="flex items-center justify-center px-4 py-12 sm:px-6">
        <div className="w-full max-w-sm animate-rise">
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900 dark:text-white">{title}</h1>
          <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>
          <div className="mt-8">{children}</div>
        </div>
      </div>
      <aside className="relative hidden overflow-hidden rounded-3xl bg-slate-900 lg:my-8 lg:flex lg:flex-col lg:justify-between lg:p-12">
        <div className="bg-grid absolute inset-0 opacity-40" aria-hidden />
        <div className="absolute -top-24 -right-24 h-72 w-72 rounded-full bg-emerald-500/25 blur-3xl" aria-hidden />
        <LogoMark className="relative h-10 w-10 [&_rect]:fill-white [&_path:last-child]:stroke-slate-900" />
        <div className="relative">
          <p className="text-2xl font-semibold tracking-tight text-white">Every link you share, measured and under your control.</p>
          <ul className="mt-8 space-y-4 text-slate-300">
            {[
              { icon: BarChart3, text: 'Clicks, unique visitors, referrers and devices' },
              { icon: QrCode, text: 'Downloadable QR codes for every link' },
              { icon: ShieldCheck, text: 'Edit, pause or expire links whenever you need' },
            ].map(({ icon: Icon, text }) => (
              <li key={text} className="flex items-center gap-3">
                <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-white/10 text-emerald-300">
                  <Icon className="h-4 w-4" aria-hidden />
                </span>
                {text}
              </li>
            ))}
          </ul>
        </div>
        <p className="relative text-sm text-slate-400">Free to use. Your data stays yours, and you can delete it at any time.</p>
      </aside>
    </div>
  );
}

export function PasswordInput({ id, value, onChange, invalid, autoComplete }: { id: string; value: string; onChange: (v: string) => void; invalid?: boolean; autoComplete: string }) {
  const [visible, setVisible] = useState(false);
  return (
    <div className="relative">
      <Input id={id} type={visible ? 'text' : 'password'} autoComplete={autoComplete} value={value} onChange={(e) => onChange(e.target.value)} invalid={invalid} className="pr-10" required />
      <button
        type="button"
        onClick={() => setVisible((v) => !v)}
        className="absolute top-1/2 right-2 -translate-y-1/2 rounded-md p-1 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200"
        aria-label={visible ? 'Hide password' : 'Show password'}
      >
        {visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
      </button>
    </div>
  );
}

function useAuthSuccess() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  return (user: Awaited<ReturnType<typeof authApi.me>>, message: string) => {
    queryClient.setQueryData(ME_KEY, user);
    toast.success(message);
    navigate(safeNext(params.get('next')), { replace: true });
  };
}

export function LoginPage() {
  useDocumentTitle('Sign in');
  const { user, isLoading } = useAuth();
  const [params] = useSearchParams();
  const onSuccess = useAuthSuccess();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const { data: config } = useConfig();

  const mutation = useMutation({
    mutationFn: () => authApi.login(email, password),
    onSuccess: (u) => onSuccess(u, `Welcome back, ${u.name.split(' ')[0]}!`),
    onError: (error) => setErrors(error instanceof ApiError ? { ...error.fieldErrors, form: error.message } : { form: 'Something went wrong.' }),
  });

  if (!isLoading && user) return <Navigate to={safeNext(params.get('next'))} replace />;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (!email.trim()) next.email = 'Please enter your email.';
    if (!password) next.password = 'Please enter your password.';
    setErrors(next);
    if (Object.keys(next).length === 0) mutation.mutate();
  };

  return (
    <AuthShell
      title="Sign in to Shortlink"
      subtitle={
        <>
          New here?{' '}
          <Link to={`/register${params.get('next') ? `?next=${encodeURIComponent(params.get('next')!)}` : ''}`} className="font-medium text-emerald-700 hover:underline dark:text-emerald-400">
            Create a free account
          </Link>
        </>
      }
    >
      <form onSubmit={submit} noValidate className="space-y-4">
        <Field label="Email" htmlFor="login-email" error={errors.email}>
          <Input id="login-email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} invalid={Boolean(errors.email)} autoFocus required />
        </Field>
        <Field label="Password" htmlFor="login-password" error={errors.password}>
          <PasswordInput id="login-password" autoComplete="current-password" value={password} onChange={setPassword} invalid={Boolean(errors.password)} />
        </Field>
        {config?.emailEnabled && (
          <p className="-mt-2 text-right text-sm">
            <Link to="/forgot-password" className="font-medium text-emerald-700 hover:underline dark:text-emerald-400">
              Forgot password?
            </Link>
          </p>
        )}
        {errors.form && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-500/10 dark:text-red-300">
            {errors.form}
          </p>
        )}
        <Button type="submit" className="w-full" size="lg" loading={mutation.isPending}>
          Sign in
        </Button>
      </form>
    </AuthShell>
  );
}

const passwordRules = [
  { label: 'At least 8 characters', test: (p: string) => p.length >= 8 },
  { label: 'A letter', test: (p: string) => /\p{L}/u.test(p) },
  { label: 'A number', test: (p: string) => /\d/.test(p) },
];

export function RegisterPage() {
  useDocumentTitle('Create account');
  const { user, isLoading } = useAuth();
  const [params] = useSearchParams();
  const onSuccess = useAuthSuccess();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});

  const mutation = useMutation({
    mutationFn: () => authApi.register(name.trim(), email.trim(), password),
    onSuccess: (u) => onSuccess(u, 'Your account is ready'),
    onError: (error) => {
      if (error instanceof ApiError) {
        const fields = { ...error.fieldErrors };
        if (error.status === 409) fields.email = error.message;
        setErrors(Object.keys(fields).length ? fields : { form: error.message });
      } else {
        setErrors({ form: 'Something went wrong.' });
      }
    },
  });

  if (!isLoading && user) return <Navigate to={safeNext(params.get('next'))} replace />;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (!name.trim()) next.name = 'Please enter your name.';
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) next.email = 'Please enter a valid email address.';
    if (!passwordRules.every((rule) => rule.test(password))) next.password = 'Please choose a stronger password.';
    if (new TextEncoder().encode(password).length > 72) next.password = 'Password must be at most 72 bytes.';
    setErrors(next);
    if (Object.keys(next).length === 0) mutation.mutate();
  };

  return (
    <AuthShell
      title="Create your account"
      subtitle={
        <>
          Already have one?{' '}
          <Link to="/login" className="font-medium text-emerald-700 hover:underline dark:text-emerald-400">
            Sign in
          </Link>
        </>
      }
    >
      <form onSubmit={submit} noValidate className="space-y-4">
        <Field label="Name" htmlFor="register-name" error={errors.name}>
          <Input id="register-name" autoComplete="name" value={name} maxLength={80} onChange={(e) => setName(e.target.value)} invalid={Boolean(errors.name)} autoFocus required />
        </Field>
        <Field label="Email" htmlFor="register-email" error={errors.email}>
          <Input id="register-email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} invalid={Boolean(errors.email)} required />
        </Field>
        <Field label="Password" htmlFor="register-password" error={errors.password}>
          <PasswordInput id="register-password" autoComplete="new-password" value={password} onChange={setPassword} invalid={Boolean(errors.password)} />
        </Field>
        <ul className="grid grid-cols-3 gap-2 text-xs" aria-label="Password requirements">
          {passwordRules.map((rule) => {
            const ok = rule.test(password);
            return (
              <li key={rule.label} className={cn('flex items-center gap-1', ok ? 'text-emerald-700 dark:text-emerald-400' : 'text-slate-500 dark:text-slate-400')}>
                <Check className={cn('h-3.5 w-3.5', !ok && 'opacity-30')} aria-hidden />
                <span>{rule.label}</span>
                <span className="sr-only">{ok ? '(met)' : '(not met)'}</span>
              </li>
            );
          })}
        </ul>
        {errors.form && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-500/10 dark:text-red-300">
            {errors.form}
          </p>
        )}
        <Button type="submit" className="w-full" size="lg" loading={mutation.isPending}>
          Create account
        </Button>
        <p className="text-center text-xs text-slate-500 dark:text-slate-400">
          By creating an account you agree to the{' '}
          <Link to="/terms" className="underline">
            Terms of Service
          </Link>{' '}
          and{' '}
          <Link to="/privacy" className="underline">
            Privacy Policy
          </Link>
          .
        </p>
      </form>
    </AuthShell>
  );
}
