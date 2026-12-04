import { useState } from 'react';
import { Download, RotateCcw } from 'lucide-react';
import { qrUrl } from '../lib/api';
import { DEFAULT_QR_STYLE, QR_PRESETS, qrStyleProblem, type QrStyle } from '../lib/qr';
import { Dialog } from './Dialog';
import { Field, Select, Skeleton } from './ui';
import { cn } from '../lib/cn';

export function QrImage({ code, className, style }: { code: string; className?: string; style?: QrStyle }) {
  const src = qrUrl(code, 'svg', { style });
  const [loadedSrc, setLoadedSrc] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);
  const loaded = loadedSrc === src;
  return (
    <div
      className={cn('relative aspect-square overflow-hidden rounded-xl border border-slate-200 p-2 dark:border-slate-700', className)}
      style={{ backgroundColor: style?.bg ?? DEFAULT_QR_STYLE.bg }}
    >
      {!loaded && !failed && <Skeleton className="absolute inset-2" />}
      {failed ? (
        <p className="flex h-full items-center justify-center p-4 text-center text-xs text-slate-500">QR code unavailable</p>
      ) : (
        <img
          src={src}
          alt={`QR code for short link ${code}`}
          className={cn('h-full w-full transition-opacity', loaded ? 'opacity-100' : 'opacity-0')}
          onLoad={() => setLoadedSrc(src)}
          onError={() => setFailed(true)}
        />
      )}
    </div>
  );
}

const PNG_SIZES = [512, 1024, 2048];

export function QrDownloads({ code, style, disabled }: { code: string; style?: QrStyle; disabled?: boolean }) {
  const [size, setSize] = useState(1024);
  const linkClass = cn(
    'inline-flex h-9 flex-1 items-center justify-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-800 shadow-sm hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800',
    disabled && 'pointer-events-none opacity-50',
  );
  return (
    <div className="flex gap-2">
      <a className={linkClass} href={qrUrl(code, 'png', { size, download: true, style })} download aria-disabled={disabled || undefined}>
        <Download className="h-4 w-4" aria-hidden /> PNG
      </a>
      {style && (
        <div className="w-32 shrink-0">
          <Select aria-label="PNG size" value={size} onChange={(e) => setSize(Number(e.target.value))}>
            {PNG_SIZES.map((s) => (
              <option key={s} value={s}>
                {s} px
              </option>
            ))}
          </Select>
        </div>
      )}
      <a className={linkClass} href={qrUrl(code, 'svg', { download: true, style })} download aria-disabled={disabled || undefined}>
        <Download className="h-4 w-4" aria-hidden /> SVG
      </a>
    </div>
  );
}

function ColorInput({ id, label, value, onChange }: { id: string; label: string; value: string; onChange: (v: string) => void }) {
  return (
    <Field label={label} htmlFor={id}>
      <div className="flex items-center gap-2">
        <input
          id={id}
          type="color"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          className="h-9 w-12 cursor-pointer rounded-md border border-slate-300 bg-transparent p-0.5 dark:border-slate-700"
        />
        <span className="font-mono text-xs text-slate-500 dark:text-slate-400">{value}</span>
      </div>
    </Field>
  );
}

export function QrDialog({ code, shortUrl, open, onClose }: { code: string; shortUrl: string; open: boolean; onClose: () => void }) {
  const [style, setStyle] = useState<QrStyle>(DEFAULT_QR_STYLE);
  const problem = qrStyleProblem(style);
  const update = (changes: Partial<QrStyle>) => setStyle((s) => ({ ...s, ...changes }));
  return (
    <Dialog open={open} onClose={onClose} title="QR code" description={shortUrl} size="lg">
      <div className="grid gap-5 sm:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
        <div>
          <QrImage code={code} style={problem ? DEFAULT_QR_STYLE : style} className="mx-auto w-full max-w-64" />
          <p className="mt-3 text-center text-xs text-slate-500 dark:text-slate-400">
            Scans open your short link, so every scan is counted in your analytics.
          </p>
        </div>
        <div className="space-y-4">
          <fieldset>
            <legend className="mb-1.5 text-sm font-medium text-slate-700 dark:text-slate-200">Style</legend>
            <div className="flex flex-wrap gap-2">
              {QR_PRESETS.map((preset) => {
                const selected = preset.fg === style.fg && preset.bg === style.bg;
                return (
                  <button
                    key={preset.name}
                    type="button"
                    aria-pressed={selected}
                    title={preset.name}
                    aria-label={`${preset.name} colors`}
                    onClick={() => update({ fg: preset.fg, bg: preset.bg })}
                    className={cn(
                      'h-8 w-8 rounded-full border-2 transition',
                      selected ? 'border-emerald-500 ring-2 ring-emerald-500/30' : 'border-slate-200 dark:border-slate-700',
                    )}
                    style={{ background: `linear-gradient(135deg, ${preset.fg} 50%, ${preset.bg} 50%)` }}
                  />
                );
              })}
            </div>
          </fieldset>
          <div className="grid grid-cols-2 gap-3">
            <ColorInput id="qr-fg" label="Code color" value={style.fg} onChange={(fg) => update({ fg })} />
            <ColorInput id="qr-bg" label="Background" value={style.bg} onChange={(bg) => update({ bg })} />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <Field label="Margin" htmlFor="qr-margin">
              <Select id="qr-margin" value={style.margin} onChange={(e) => update({ margin: Number(e.target.value) })}>
                {[0, 1, 2, 4, 6, 8].map((m) => (
                  <option key={m} value={m}>
                    {m === 0 ? 'None' : `${m} modules`}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Error correction" htmlFor="qr-ecc" hint="Higher survives damage and logos.">
              <Select id="qr-ecc" value={style.ecc} onChange={(e) => update({ ecc: e.target.value as QrStyle['ecc'] })}>
                <option value="L">Low (7%)</option>
                <option value="M">Medium (15%)</option>
                <option value="Q">Quartile (25%)</option>
                <option value="H">High (30%)</option>
              </Select>
            </Field>
          </div>
          {problem && (
            <p role="alert" className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-800 dark:bg-amber-500/10 dark:text-amber-300">
              {problem}
            </p>
          )}
          <button
            type="button"
            onClick={() => setStyle(DEFAULT_QR_STYLE)}
            className="inline-flex items-center gap-1 text-xs font-medium text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white"
          >
            <RotateCcw className="h-3.5 w-3.5" aria-hidden /> Reset to default
          </button>
        </div>
      </div>
      <div className="mt-5">
        <QrDownloads code={code} style={style} disabled={Boolean(problem)} />
      </div>
    </Dialog>
  );
}
