/** Mirrors PageMeta.java so head tags stay correct after client-side navigation. */
export interface PageMeta {
  description: string;
  indexable: boolean;
}

export const DEFAULT_DESCRIPTION =
  'Shorten long URLs, choose custom aliases, generate QR codes and see who clicks, with privacy-friendly analytics.';

const PUBLIC_PAGES: Record<string, string> = {
  '/': DEFAULT_DESCRIPTION,
  '/about': 'What Shortlink is, how it works and how it handles your data.',
  '/privacy': 'What Shortlink collects when you create or click a short link, and what it never stores.',
  '/terms': 'The rules for using Shortlink, including what links are not allowed.',
  '/register': 'Sign up to manage your short links, choose custom aliases and see click analytics.',
  '/login': 'Sign in to your Shortlink dashboard.',
};

export function pageMetaFor(pathname: string): PageMeta {
  const description = PUBLIC_PAGES[pathname];
  return description ? { description, indexable: true } : { description: DEFAULT_DESCRIPTION, indexable: false };
}

function setMeta(selector: string, attribute: 'name' | 'property', key: string, content: string) {
  let element = document.head.querySelector<HTMLMetaElement>(selector);
  if (!element) {
    element = document.createElement('meta');
    element.setAttribute(attribute, key);
    document.head.appendChild(element);
  }
  element.content = content;
}

/** Updates description, robots, canonical and og:url for the current route. */
export function applyPageMeta(pathname: string, origin = window.location.origin) {
  const meta = pageMetaFor(pathname);
  setMeta('meta[name="description"]', 'name', 'description', meta.description);
  setMeta('meta[property="og:description"]', 'property', 'og:description', meta.description);
  setMeta('meta[name="robots"]', 'name', 'robots', meta.indexable ? 'index, follow' : 'noindex, nofollow');
  setMeta('meta[property="og:url"]', 'property', 'og:url', origin + pathname);
  let canonical = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]');
  if (meta.indexable) {
    if (!canonical) {
      canonical = document.createElement('link');
      canonical.rel = 'canonical';
      document.head.appendChild(canonical);
    }
    canonical.href = origin + pathname;
  } else {
    canonical?.remove();
  }
}
