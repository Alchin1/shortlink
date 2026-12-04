import { useMutation } from '@tanstack/react-query';
import { MailWarning } from 'lucide-react';
import { toast } from 'sonner';
import { Button } from './ui';
import { ApiError, authApi } from '../lib/api';
import { useAuth } from '../hooks/useAuth';
import { useConfig } from '../hooks/useConfig';

/** Reminds signed-in users with an unconfirmed email to verify it (only when the server can send email). */
export function VerifyEmailBanner() {
  const { user } = useAuth();
  const { data: config } = useConfig();
  const resend = useMutation({
    mutationFn: authApi.resendVerification,
    onSuccess: () => toast.success(`Verification email sent to ${user?.email}`),
    onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Could not send the email. Please try again.'),
  });
  if (!user || user.emailVerified || !config?.emailEnabled) return null;
  return (
    <div className="mb-6 flex flex-col gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900 sm:flex-row sm:items-center sm:justify-between dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-200">
      <p className="flex items-start gap-2">
        <MailWarning className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
        <span>
          Please confirm your email address, <strong className="break-all">{user.email}</strong>, so you can recover your account if you forget your password.
        </span>
      </p>
      <Button variant="secondary" size="sm" loading={resend.isPending} disabled={resend.isSuccess} onClick={() => resend.mutate()}>
        {resend.isSuccess ? 'Email sent' : 'Resend email'}
      </Button>
    </div>
  );
}
