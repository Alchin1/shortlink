export type UrlCheck = { ok: true; url: string } | { ok: false; error: string };

const HAS_SCHEME = /^[a-z][a-z0-9+.-]*:\/\//i;
const OTHER_SCHEME = /^(javascript|data|mailto|ftp|file|vbscript|tel|sms):/i;

/**
 * Light client-side check for instant feedback; the server performs the authoritative validation.
 * Adds https:// when the scheme is missing ("example.com" becomes "https://example.com/").
 */
export function normalizeUrl(input: string): UrlCheck {
  const trimmed = input.trim();
  if (!trimmed) return { ok: false, error: 'Please enter a URL.' };
  const candidate = HAS_SCHEME.test(trimmed) || OTHER_SCHEME.test(trimmed) ? trimmed : `https://${trimmed}`;
  let url: URL;
  try {
    url = new URL(candidate);
  } catch {
    return { ok: false, error: 'Please enter a valid URL, for example https://example.com/page.' };
  }
  if (url.protocol !== 'http:' && url.protocol !== 'https:') {
    return { ok: false, error: 'Only http:// and https:// URLs can be shortened.' };
  }
  if (!url.hostname.includes('.') && !url.hostname.startsWith('[')) {
    return { ok: false, error: 'Please enter a valid URL with a domain name.' };
  }
  if (url.href.length > 2048) return { ok: false, error: 'URLs can be at most 2048 characters.' };
  return { ok: true, url: url.href };
}

export const ALIAS_PATTERN = /^[A-Za-z0-9_-]{3,32}$/;

export function aliasError(alias: string): string | null {
  if (!alias) return null;
  return ALIAS_PATTERN.test(alias) ? null : 'Use 3–32 letters, numbers, hyphens or underscores.';
}

/** "https://www.example.com/a/b?c" → "example.com/a/b?c" for compact display. */
export function displayUrl(url: string): string {
  return url.replace(/^https?:\/\//, '').replace(/^www\./, '').replace(/\/$/, '');
}

export function hostOf(url: string): string {
  try {
    return new URL(url).hostname.replace(/^www\./, '');
  } catch {
    return url;
  }
}
