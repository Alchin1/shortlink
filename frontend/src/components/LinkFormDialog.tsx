import { useEffect, useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Dialog } from './Dialog';
import { Button, Field, Input } from './ui';
import { ApiError, linksApi } from '../lib/api';
import { aliasError, normalizeUrl } from '../lib/url';
import { fromDateTimeLocal, toDateTimeLocal } from '../lib/format';
import type { Link } from '../lib/types';

interface Props {
  open: boolean;
  onClose: () => void;
  /** When given, the dialog edits this link; otherwise it creates a new one. */
  link?: Link | null;
  onSaved?: (link: Link) => void;
}

interface FormState {
  url: string;
  alias: string;
  title: string;
  expiresAt: string;
  active: boolean;
  protect: boolean;
  password: string;
}

function initialState(link?: Link | null): FormState {
  return {
    url: link?.originalUrl ?? '',
    alias: link?.code ?? '',
    title: link?.title ?? '',
    expiresAt: toDateTimeLocal(link?.expiresAt ?? null),
    active: link?.active ?? true,
    protect: link?.passwordProtected ?? false,
    password: '',
  };
}

export function LinkFormDialog({ open, onClose, link, onSaved }: Props) {
  const editing = Boolean(link);
  const queryClient = useQueryClient();
  const [form, setForm] = useState<FormState>(() => initialState(link));
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (open) {
      setForm(initialState(link));
      setErrors({});
    }
  }, [open, link]);

  const mutation = useMutation({
    mutationFn: async (state: FormState) => {
      const url = normalizeUrl(state.url);
      if (!url.ok) throw new ApiError(400, url.error, { url: url.error });
      const expiresAt = fromDateTimeLocal(state.expiresAt);
      const alias = state.alias.trim();
      const password = state.protect && state.password ? state.password : undefined;
      if (link) {
        return linksApi.update(link.id, {
          url: url.url,
          alias: alias || undefined,
          title: state.title.trim(),
          expiresAt,
          active: state.active,
          password,
          removePassword: link.passwordProtected && !state.protect ? true : undefined,
        });
      }
      return linksApi.create({ url: url.url, alias: alias || undefined, title: state.title.trim() || undefined, expiresAt, password });
    },
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['links'] });
      queryClient.invalidateQueries({ queryKey: ['overview'] });
      queryClient.invalidateQueries({ queryKey: ['link', saved.id] });
      queryClient.invalidateQueries({ queryKey: ['analytics', saved.id] });
      toast.success(editing ? 'Link updated' : 'Short link created');
      onSaved?.(saved);
      onClose();
    },
    onError: (error) => {
      if (error instanceof ApiError) {
        const fieldErrors = { ...error.fieldErrors };
        if (error.status === 409) fieldErrors.alias = error.message;
        if (Object.keys(fieldErrors).length === 0) fieldErrors.form = error.message;
        setErrors(fieldErrors);
      } else {
        setErrors({ form: 'Something went wrong. Please try again.' });
      }
    },
  });

  const submit = (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    const url = normalizeUrl(form.url);
    if (!url.ok) next.url = url.error;
    const aliasProblem = aliasError(form.alias.trim());
    if (aliasProblem) next.alias = aliasProblem;
    const expires = fromDateTimeLocal(form.expiresAt);
    if (expires && new Date(expires) <= new Date() && expires !== link?.expiresAt) next.expiresAt = 'Choose a time in the future.';
    const needsPassword = form.protect && !link?.passwordProtected;
    if (needsPassword && form.password.length === 0) next.password = 'Enter a password for visitors.';
    else if (form.protect && form.password.length > 0 && form.password.length < 4) next.password = 'Use at least 4 characters.';
    setErrors(next);
    if (Object.keys(next).length === 0) mutation.mutate(form);
  };

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => setForm((f) => ({ ...f, [key]: value }));

  return (
    <Dialog
      open={open}
      onClose={() => !mutation.isPending && onClose()}
      title={editing ? 'Edit link' : 'Create a short link'}
      description={editing ? 'Changes apply to the live short link immediately.' : 'Paste a long URL and customise it if you like.'}
    >
      <form onSubmit={submit} noValidate className="space-y-4">
        <Field label="Destination URL" htmlFor="link-url" error={errors.url}>
          <Input
            id="link-url"
            type="url"
            inputMode="url"
            autoComplete="off"
            placeholder="https://example.com/a/very/long/link"
            value={form.url}
            onChange={(e) => set('url', e.target.value)}
            invalid={Boolean(errors.url)}
            aria-describedby={errors.url ? 'link-url-error' : undefined}
            autoFocus
          />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field
            label="Custom alias"
            htmlFor="link-alias"
            optional={!editing}
            error={errors.alias}
            hint={editing ? 'Changing it frees the old short link.' : 'Leave empty for a random 7-character code.'}
          >
            <div className="flex">
              <span className="inline-flex items-center rounded-l-lg border border-r-0 border-slate-300 bg-slate-50 px-2.5 font-mono text-xs text-slate-500 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-400">
                /
              </span>
              <Input
                id="link-alias"
                autoComplete="off"
                spellCheck={false}
                placeholder="spring-sale"
                className="rounded-l-none font-mono"
                value={form.alias}
                onChange={(e) => set('alias', e.target.value.replace(/\s/g, ''))}
                invalid={Boolean(errors.alias)}
                maxLength={32}
              />
            </div>
          </Field>
          <Field label="Title" htmlFor="link-title" optional error={errors.title} hint="Only visible to you.">
            <Input id="link-title" placeholder="Spring campaign" value={form.title} maxLength={200} onChange={(e) => set('title', e.target.value)} />
          </Field>
        </div>
        <Field label="Expires" htmlFor="link-expires" optional error={errors.expiresAt} hint="After this time the link stops redirecting.">
          <div className="flex gap-2">
            <Input id="link-expires" type="datetime-local" value={form.expiresAt} onChange={(e) => set('expiresAt', e.target.value)} invalid={Boolean(errors.expiresAt)} />
            {form.expiresAt && (
              <Button variant="ghost" onClick={() => set('expiresAt', '')}>
                Clear
              </Button>
            )}
          </div>
        </Field>
        <div className="rounded-xl border border-slate-200 px-4 py-3 dark:border-slate-700">
          <label className="flex cursor-pointer items-center justify-between gap-4">
            <span>
              <span className="block text-sm font-medium">Require a password</span>
              <span className="block text-xs text-slate-500 dark:text-slate-400">Visitors must enter it before they are redirected.</span>
            </span>
            <input
              type="checkbox"
              className="h-5 w-5 accent-emerald-600"
              checked={form.protect}
              onChange={(e) => set('protect', e.target.checked)}
            />
          </label>
          {form.protect && (
            <div className="mt-3">
              <Field
                label={link?.passwordProtected ? 'New password' : 'Password'}
                htmlFor="link-password"
                optional={link?.passwordProtected}
                error={errors.password}
                hint={link?.passwordProtected ? 'Leave empty to keep the current password.' : 'At least 4 characters. Share it separately from the link.'}
              >
                <Input
                  id="link-password"
                  type="password"
                  autoComplete="new-password"
                  value={form.password}
                  maxLength={72}
                  onChange={(e) => set('password', e.target.value)}
                  invalid={Boolean(errors.password)}
                />
              </Field>
            </div>
          )}
        </div>
        {editing && (
          <label className="flex cursor-pointer items-center justify-between gap-4 rounded-xl border border-slate-200 px-4 py-3 dark:border-slate-700">
            <span>
              <span className="block text-sm font-medium">Link enabled</span>
              <span className="block text-xs text-slate-500 dark:text-slate-400">Disabled links show an “unavailable” page instead of redirecting.</span>
            </span>
            <input type="checkbox" className="h-5 w-5 accent-emerald-600" checked={form.active} onChange={(e) => set('active', e.target.checked)} />
          </label>
        )}
        {errors.form && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-500/10 dark:text-red-300">
            {errors.form}
          </p>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
            Cancel
          </Button>
          <Button type="submit" loading={mutation.isPending}>
            {editing ? 'Save changes' : 'Create link'}
          </Button>
        </div>
      </form>
    </Dialog>
  );
}
