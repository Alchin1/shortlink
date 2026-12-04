/** QR code styling options; mirrors the server-side validation in QrStyle.java. */
export interface QrStyle {
  fg: string;
  bg: string;
  margin: number;
  ecc: 'L' | 'M' | 'Q' | 'H';
}

export const DEFAULT_QR_STYLE: QrStyle = { fg: '#0b1220', bg: '#ffffff', margin: 2, ecc: 'M' };
export const MIN_QR_CONTRAST = 4;

export const QR_PRESETS: { name: string; fg: string; bg: string }[] = [
  { name: 'Classic', fg: '#0b1220', bg: '#ffffff' },
  { name: 'Emerald', fg: '#065f46', bg: '#ffffff' },
  { name: 'Ocean', fg: '#1e3a8a', bg: '#eff6ff' },
  { name: 'Plum', fg: '#581c87', bg: '#faf5ff' },
  { name: 'Ember', fg: '#7c2d12', bg: '#fff7ed' },
];

function channel(value: number) {
  const c = value / 255;
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
}

export function luminance(hex: string): number {
  const n = parseInt(hex.replace('#', ''), 16);
  return 0.2126 * channel((n >> 16) & 255) + 0.7152 * channel((n >> 8) & 255) + 0.0722 * channel(n & 255);
}

export function contrastRatio(a: string, b: string): number {
  const [la, lb] = [luminance(a), luminance(b)];
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

/** Returns a reason the colors would be hard to scan, or null when they are fine. */
export function qrStyleProblem(style: Pick<QrStyle, 'fg' | 'bg'>): string | null {
  if (!/^#[0-9a-f]{6}$/i.test(style.fg) || !/^#[0-9a-f]{6}$/i.test(style.bg)) return 'Choose valid colors.';
  if (luminance(style.fg) >= luminance(style.bg)) return 'The code color must be darker than the background.';
  if (contrastRatio(style.fg, style.bg) < MIN_QR_CONTRAST) return 'These colors are too similar to scan reliably.';
  return null;
}

export function qrStyleParams(style: QrStyle): Record<string, string> {
  const params: Record<string, string> = {};
  if (style.fg.toLowerCase() !== DEFAULT_QR_STYLE.fg) params.fg = style.fg.slice(1).toLowerCase();
  if (style.bg.toLowerCase() !== DEFAULT_QR_STYLE.bg) params.bg = style.bg.slice(1).toLowerCase();
  if (style.margin !== DEFAULT_QR_STYLE.margin) params.margin = String(style.margin);
  if (style.ecc !== DEFAULT_QR_STYLE.ecc) params.ecc = style.ecc;
  return params;
}
