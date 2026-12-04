import { useState } from 'react';
import { Download } from 'lucide-react';
import { qrUrl } from '../lib/api';
import { Dialog } from './Dialog';
import { Skeleton } from './ui';
import { cn } from '../lib/cn';

export function QrImage({ code, className }: { code: string; className?: string }) {
  const [loaded, setLoaded] = useState(false);
  const [failed, setFailed] = useState(false);
  return (
    <div className={cn('relative aspect-square overflow-hidden rounded-xl border border-slate-200 bg-white p-2 dark:border-slate-700', className)}>
      {!loaded && !failed && <Skeleton className="absolute inset-2" />}
      {failed ? (
        <p className="flex h-full items-center justify-center p-4 text-center text-xs text-slate-500">QR code unavailable</p>
      ) : (
        <img
          src={qrUrl(code, 'svg')}
          alt={`QR code for short link ${code}`}
          className={cn('h-full w-full transition-opacity', loaded ? 'opacity-100' : 'opacity-0')}
          onLoad={() => setLoaded(true)}
          onError={() => setFailed(true)}
        />
      )}
    </div>
  );
}

export function QrDownloads({ code }: { code: string }) {
  const linkClass =
    'inline-flex h-9 flex-1 items-center justify-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-800 shadow-sm hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800';
  return (
    <div className="flex gap-2">
      <a className={linkClass} href={qrUrl(code, 'png', { size: 1024, download: true })} download>
        <Download className="h-4 w-4" aria-hidden /> PNG
      </a>
      <a className={linkClass} href={qrUrl(code, 'svg', { download: true })} download>
        <Download className="h-4 w-4" aria-hidden /> SVG
      </a>
    </div>
  );
}

export function QrDialog({ code, shortUrl, open, onClose }: { code: string; shortUrl: string; open: boolean; onClose: () => void }) {
  return (
    <Dialog open={open} onClose={onClose} title="QR code" description={shortUrl} size="sm">
      <QrImage code={code} className="mx-auto w-full max-w-64" />
      <p className="mt-4 mb-3 text-center text-xs text-slate-500 dark:text-slate-400">
        Scans open your short link, so every scan is counted in your analytics.
      </p>
      <QrDownloads code={code} />
    </Dialog>
  );
}
