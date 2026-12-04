import { describe, expect, it } from 'vitest';
import { analyticsCsvUrl, ApiError, linksApi, request, updateFrom } from './api';
import { jsonResponse, mockFetch } from '../test/utils';
import type { Link } from './types';

describe('request', () => {
  it('sends the CSRF token from the cookie on writes only', async () => {
    document.cookie = 'XSRF-TOKEN=abc%20123; path=/';
    const fetchMock = mockFetch(() => jsonResponse(200, { ok: true }));
    await request('/api/thing', { method: 'POST', body: { a: 1 } });
    await request('/api/thing');
    const [, writeInit] = fetchMock.mock.calls[0]!;
    const [, readInit] = fetchMock.mock.calls[1]!;
    expect((writeInit!.headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc 123');
    expect((writeInit!.headers as Record<string, string>)['Content-Type']).toBe('application/json');
    expect(writeInit!.credentials).toBe('same-origin');
    expect((readInit!.headers as Record<string, string>)['X-XSRF-TOKEN']).toBeUndefined();
  });

  it('turns error responses into ApiError with server message and field errors', async () => {
    mockFetch(() => jsonResponse(400, { message: 'Please enter a URL.', errors: { url: 'Please enter a URL.' } }));
    const error = (await request('/api/links', { method: 'POST', body: {} }).catch((e) => e)) as ApiError;
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(400);
    expect(error.message).toBe('Please enter a URL.');
    expect(error.fieldErrors).toEqual({ url: 'Please enter a URL.' });
  });

  it('exposes Retry-After for rate-limited requests', async () => {
    mockFetch(() => jsonResponse(429, { message: 'Too many requests.' }, { 'Retry-After': '42' }));
    const error = (await request('/api/links', { method: 'POST' }).catch((e) => e)) as ApiError;
    expect(error.status).toBe(429);
    expect(error.retryAfter).toBe(42);
  });

  it('reports network failures with a friendly message', async () => {
    mockFetch(() => {
      throw new TypeError('Failed to fetch');
    });
    const error = (await request('/api/auth/me').catch((e) => e)) as ApiError;
    expect(error.status).toBe(0);
    expect(error.message).toMatch(/can’t reach/i);
  });

  it('refreshes a missing CSRF token once and retries the write', async () => {
    let writes = 0;
    const fetchMock = mockFetch((_url, init) => {
      if (init.method === 'POST') {
        writes += 1;
        return writes === 1 ? jsonResponse(403, { message: 'Your security token is missing or expired.' }) : jsonResponse(201, { id: 1 });
      }
      document.cookie = 'XSRF-TOKEN=fresh; path=/';
      return jsonResponse(401, { message: 'Please sign in.' });
    });
    await expect(request('/api/links', { method: 'POST', body: {} })).resolves.toEqual({ id: 1 });
    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect((fetchMock.mock.calls[2]![1]!.headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('fresh');
  });

  it('returns undefined for 204 responses', async () => {
    mockFetch(() => new Response(null, { status: 204 }));
    await expect(linksApi.remove(5)).resolves.toBeUndefined();
  });
});

describe('linksApi.list', () => {
  it('encodes query parameters', async () => {
    const fetchMock = mockFetch(() => jsonResponse(200, { items: [], page: 0, size: 10, totalItems: 0, totalPages: 0 }));
    await linksApi.list({ q: 'a&b', status: 'active', sort: 'clicks', page: 2 });
    expect(fetchMock.mock.calls[0]![0]).toBe('/api/links?q=a%26b&status=active&sort=clicks&page=2&size=10');
  });
});

describe('updateFrom', () => {
  it('keeps every current field and overrides the given ones', () => {
    const link = { originalUrl: 'https://e.com/', code: 'abc1234', title: null, expiresAt: null, active: true } as Link;
    expect(updateFrom(link, { active: false })).toEqual({ url: 'https://e.com/', alias: 'abc1234', title: '', expiresAt: null, active: false });
  });
});

describe('analyticsCsvUrl', () => {
  it('builds a same-origin export URL with range, time zone and dataset', () => {
    const url = new URL(analyticsCsvUrl(42, 7, 'clicks'), 'http://localhost');
    expect(url.pathname).toBe('/api/links/42/analytics.csv');
    expect(url.searchParams.get('days')).toBe('7');
    expect(url.searchParams.get('dataset')).toBe('clicks');
    expect(url.searchParams.get('tz')).toBeTruthy();
  });
});
