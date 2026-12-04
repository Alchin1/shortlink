import { beforeEach, describe, expect, it } from 'vitest';
import { applyPageMeta, pageMetaFor } from './pageMeta';

describe('page meta', () => {
  beforeEach(() => {
    document.head.innerHTML = '<meta name="description" content="old" />';
  });

  it('marks only public pages as indexable', () => {
    expect(pageMetaFor('/about').indexable).toBe(true);
    expect(pageMetaFor('/dashboard').indexable).toBe(false);
    expect(pageMetaFor('/links/3').indexable).toBe(false);
  });

  it('updates description, robots and canonical for public pages', () => {
    applyPageMeta('/privacy', 'https://sl.example');
    expect(document.head.querySelector('meta[name="description"]')?.getAttribute('content')).toMatch(/collects/);
    expect(document.head.querySelector('meta[name="robots"]')?.getAttribute('content')).toBe('index, follow');
    expect(document.head.querySelector('link[rel="canonical"]')?.getAttribute('href')).toBe('https://sl.example/privacy');
  });

  it('removes the canonical link and adds noindex on private pages', () => {
    applyPageMeta('/about', 'https://sl.example');
    applyPageMeta('/settings', 'https://sl.example');
    expect(document.head.querySelector('link[rel="canonical"]')).toBeNull();
    expect(document.head.querySelector('meta[name="robots"]')?.getAttribute('content')).toBe('noindex, nofollow');
  });
});
