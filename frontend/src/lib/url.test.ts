import { describe, expect, it } from 'vitest';
import { aliasError, displayUrl, hostOf, normalizeUrl } from './url';

describe('normalizeUrl', () => {
  it('adds https:// when the scheme is missing', () => {
    expect(normalizeUrl('example.com/page')).toEqual({ ok: true, url: 'https://example.com/page' });
  });

  it('keeps explicit http and https URLs', () => {
    expect(normalizeUrl('  http://example.com/a?b=1 ')).toEqual({ ok: true, url: 'http://example.com/a?b=1' });
    expect(normalizeUrl('https://sub.example.co.uk')).toEqual({ ok: true, url: 'https://sub.example.co.uk/' });
  });

  it.each([
    ['', 'Please enter a URL.'],
    ['javascript:alert(1)', 'Only http:// and https:// URLs can be shortened.'],
    ['ftp://example.com', 'Only http:// and https:// URLs can be shortened.'],
    ['localhost', 'Please enter a valid URL with a domain name.'],
    ['https://exa mple.com', 'Please enter a valid URL, for example https://example.com/page.'],
  ])('rejects %j', (input, message) => {
    expect(normalizeUrl(input)).toEqual({ ok: false, error: message });
  });

  it('punycodes international domain names', () => {
    const result = normalizeUrl('https://bücher.example/');
    expect(result).toEqual({ ok: true, url: 'https://xn--bcher-kva.example/' });
  });
});

describe('aliasError', () => {
  it('accepts valid aliases and empty input', () => {
    expect(aliasError('')).toBeNull();
    expect(aliasError('spring-sale_2026')).toBeNull();
  });
  it('rejects bad aliases', () => {
    expect(aliasError('ab')).not.toBeNull();
    expect(aliasError('has space')).not.toBeNull();
    expect(aliasError('a'.repeat(33))).not.toBeNull();
  });
});

describe('display helpers', () => {
  it('strips scheme, www and trailing slash', () => {
    expect(displayUrl('https://www.example.com/')).toBe('example.com');
    expect(displayUrl('http://sho.rt/abc1234')).toBe('sho.rt/abc1234');
    expect(hostOf('https://www.example.com/x')).toBe('example.com');
  });
});
