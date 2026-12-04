import { useState } from 'react';
import { Link as RouterLink } from 'react-router';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { BarChart3, Pause, Pencil, Play, QrCode, Trash2 } from 'lucide-react';
import { toast } from 'sonner';
import { Button } from './ui';
import { CopyButton } from './CopyButton';
import { QrDialog } from './QrPanel';
import { LinkFormDialog } from './LinkFormDialog';
import { ConfirmDialog } from './ConfirmDialog';
import { ApiError, linksApi, updateFrom } from '../lib/api';
import type { Link } from '../lib/types';

export function useLinkMutations(onDeleted?: () => void) {
  const queryClient = useQueryClient();
  const refresh = (id: number) => {
    queryClient.invalidateQueries({ queryKey: ['links'] });
    queryClient.invalidateQueries({ queryKey: ['overview'] });
    queryClient.invalidateQueries({ queryKey: ['link', id] });
    queryClient.invalidateQueries({ queryKey: ['analytics', id] });
  };
  const toggle = useMutation({
    mutationFn: (link: Link) => linksApi.update(link.id, updateFrom(link, { active: !link.active })),
    onSuccess: (link) => {
      refresh(link.id);
      toast.success(link.active ? 'Link enabled' : 'Link paused: visitors will see an “unavailable” page');
    },
    onError: (error) => toast.error(error instanceof ApiError ? error.message : 'Could not update the link'),
  });
  const remove = useMutation({
    mutationFn: (link: Link) => linksApi.remove(link.id).then(() => link),
    onSuccess: (link) => {
      queryClient.removeQueries({ queryKey: ['link', link.id] });
      queryClient.removeQueries({ queryKey: ['analytics', link.id] });
      queryClient.invalidateQueries({ queryKey: ['links'] });
      queryClient.invalidateQueries({ queryKey: ['overview'] });
      toast.success('Link deleted');
      onDeleted?.();
    },
    onError: (error) => toast.error(error instanceof ApiError ? error.message : 'Could not delete the link'),
  });
  return { toggle, remove };
}

/** Copy, QR, analytics, edit, pause/resume and delete for one link. */
export function LinkActions({ link, showAnalytics = true, onDeleted }: { link: Link; showAnalytics?: boolean; onDeleted?: () => void }) {
  const [dialog, setDialog] = useState<'qr' | 'edit' | 'delete' | null>(null);
  const { toggle, remove } = useLinkMutations(onDeleted);
  const close = () => setDialog(null);

  return (
    <div className="flex items-center gap-1">
      <CopyButton text={link.shortUrl} iconOnly variant="ghost" />
      <Button variant="ghost" size="icon" onClick={() => setDialog('qr')} aria-label={`QR code for ${link.code}`} title="QR code">
        <QrCode className="h-4 w-4" />
      </Button>
      {showAnalytics && (
        <RouterLink
          to={`/links/${link.id}`}
          className="inline-flex h-9 w-9 items-center justify-center rounded-lg text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white"
          aria-label={`Analytics for ${link.code}`}
          title="Analytics"
        >
          <BarChart3 className="h-4 w-4" />
        </RouterLink>
      )}
      <Button variant="ghost" size="icon" onClick={() => setDialog('edit')} aria-label={`Edit ${link.code}`} title="Edit">
        <Pencil className="h-4 w-4" />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        onClick={() => toggle.mutate(link)}
        loading={toggle.isPending}
        aria-label={link.active ? `Pause ${link.code}` : `Resume ${link.code}`}
        title={link.active ? 'Pause link' : 'Resume link'}
      >
        {!toggle.isPending && (link.active ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />)}
      </Button>
      <Button
        variant="ghost"
        size="icon"
        onClick={() => setDialog('delete')}
        aria-label={`Delete ${link.code}`}
        title="Delete"
        className="hover:bg-red-50 hover:text-red-600 dark:hover:bg-red-500/10 dark:hover:text-red-400"
      >
        <Trash2 className="h-4 w-4" />
      </Button>

      <QrDialog code={link.code} shortUrl={link.shortUrl} open={dialog === 'qr'} onClose={close} />
      <LinkFormDialog open={dialog === 'edit'} onClose={close} link={link} />
      <ConfirmDialog
        open={dialog === 'delete'}
        onClose={close}
        title="Delete this link?"
        description={
          <>
            <span className="font-mono font-medium text-slate-900 dark:text-white">/{link.code}</span> will stop working immediately and its click history will be
            permanently deleted. This can’t be undone.
          </>
        }
        confirmLabel="Delete link"
        loading={remove.isPending}
        onConfirm={() => remove.mutate(link, { onSettled: close })}
      />
    </div>
  );
}
