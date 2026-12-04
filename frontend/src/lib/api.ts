import { qrStyleParams, type QrStyle } from './qr';
import type {
  ClientConfig,
  CreateLinkInput,
  Link,
  LinkAnalytics,
  LinkSort,
  LinkStatusFilter,
  Overview,
  Page,
  UpdateLinkInput,
  User,
} from './types';

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;
  readonly retryAfter?: number;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}, retryAfter?: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.retryAfter = retryAfter;
  }
}

const DEFAULT_MESSAGES: Record<number, string> = {
  400: 'Please check the details and try again.',
  401: 'Please sign in to continue.',
  403: "You don't have permission to do that.",
  404: 'We couldn’t find what you were looking for.',
  409: 'That conflicts with existing data.',
  429: 'Too many requests. Please slow down and try again shortly.',
};

function readCookie(name: string): string | undefined {
  const match = document.cookie.split('; ').find((part) => part.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.slice(name.length + 1)) : undefined;
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  signal?: AbortSignal;
}

async function send(path: string, { method = 'GET', body, signal }: RequestOptions): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (method !== 'GET') {
    const token = readCookie('XSRF-TOKEN');
    if (token) headers['X-XSRF-TOKEN'] = token;
  }
  try {
    return await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      credentials: 'same-origin',
      signal,
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiError(0, 'Can’t reach Shortlink right now. Check your connection and try again.');
  }
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  let response = await send(path, options);

  // The CSRF cookie can be missing (e.g. after a browser restart). Fetch a fresh one and retry once.
  if (response.status === 403 && options.method && options.method !== 'GET') {
    const peek = await response.clone().json().catch(() => null);
    if (typeof peek?.message === 'string' && peek.message.includes('security token')) {
      await send('/api/auth/me', {});
      response = await send(path, options);
    }
  }

  if (response.status === 204) return undefined as T;
  const text = await response.text();
  let data: unknown = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  if (!response.ok) {
    const body = (data ?? {}) as { message?: string; errors?: Record<string, string> };
    const retryAfter = Number(response.headers.get('Retry-After')) || undefined;
    throw new ApiError(
      response.status,
      body.message ?? DEFAULT_MESSAGES[response.status] ?? 'Something went wrong. Please try again.',
      body.errors ?? {},
      retryAfter,
    );
  }
  return data as T;
}

export const authApi = {
  me: () => request<User>('/api/auth/me'),
  login: (email: string, password: string) =>
    request<User>('/api/auth/login', { method: 'POST', body: { email, password } }),
  register: (name: string, email: string, password: string) =>
    request<User>('/api/auth/register', { method: 'POST', body: { name, email, password } }),
  logout: () => request<void>('/api/auth/logout', { method: 'POST' }),
  forgotPassword: (email: string) => request<void>('/api/auth/forgot-password', { method: 'POST', body: { email } }),
  resetPassword: (token: string, password: string) =>
    request<void>('/api/auth/reset-password', { method: 'POST', body: { token, password } }),
  verifyEmail: (token: string) => request<User>('/api/auth/verify-email', { method: 'POST', body: { token } }),
  resendVerification: () => request<void>('/api/auth/verify-email/send', { method: 'POST' }),
  changePassword: (currentPassword: string, newPassword: string) =>
    request<User>('/api/auth/password', { method: 'PUT', body: { currentPassword, newPassword } }),
  deleteAccount: (password: string) => request<void>('/api/auth/me', { method: 'DELETE', body: { password } }),
};

export interface LinkQuery {
  q?: string;
  status?: LinkStatusFilter;
  sort?: LinkSort;
  page?: number;
  size?: number;
}

export function browserTimeZone(): string {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
  } catch {
    return 'UTC';
  }
}

export const linksApi = {
  create: (input: CreateLinkInput) => request<Link>('/api/links', { method: 'POST', body: input }),
  list: (query: LinkQuery, signal?: AbortSignal) => {
    const params = new URLSearchParams();
    if (query.q) params.set('q', query.q);
    if (query.status) params.set('status', query.status);
    if (query.sort) params.set('sort', query.sort);
    params.set('page', String(query.page ?? 0));
    params.set('size', String(query.size ?? 10));
    return request<Page<Link>>(`/api/links?${params}`, { signal });
  },
  get: (id: number) => request<Link>(`/api/links/${id}`),
  update: (id: number, input: UpdateLinkInput) => request<Link>(`/api/links/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => request<void>(`/api/links/${id}`, { method: 'DELETE' }),
  analytics: (id: number, days: number) =>
    request<LinkAnalytics>(`/api/links/${id}/analytics?days=${days}&tz=${encodeURIComponent(browserTimeZone())}`),
};

export const configApi = {
  get: () => request<ClientConfig>('/api/config'),
};

export const unlockApi = {
  unlock: (code: string, password: string, referrer?: string) =>
    request<{ url: string }>(`/api/unlock/${encodeURIComponent(code)}`, {
      method: 'POST',
      body: { password, referrer: referrer || undefined },
    }),
};

export const statsApi = {
  overview: (days: number) =>
    request<Overview>(`/api/stats/overview?days=${days}&tz=${encodeURIComponent(browserTimeZone())}`),
};

/** Same-origin download URL for a link's analytics as CSV (sent with the session cookie). */
export function analyticsCsvUrl(id: number, days: number, dataset: 'daily' | 'clicks') {
  const params = new URLSearchParams({ days: String(days), tz: browserTimeZone(), dataset });
  return `/api/links/${id}/analytics.csv?${params}`;
}

export function qrUrl(
  code: string,
  format: 'png' | 'svg' = 'png',
  options: { size?: number; download?: boolean; style?: QrStyle } = {},
) {
  const params = new URLSearchParams({ format, ...(options.style ? qrStyleParams(options.style) : {}) });
  if (format === 'png') params.set('size', String(options.size ?? 512));
  if (options.download) params.set('download', 'true');
  return `/api/qr/${encodeURIComponent(code)}?${params}`;
}

/** Updates the link with all current fields, overriding only what is given. */
export function updateFrom(link: Link, changes: Partial<UpdateLinkInput>): UpdateLinkInput {
  return {
    url: link.originalUrl,
    alias: link.code,
    title: link.title ?? '',
    expiresAt: link.expiresAt,
    active: link.active,
    ...changes,
  };
}
