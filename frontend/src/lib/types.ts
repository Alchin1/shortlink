export type LinkStatus = 'active' | 'expired' | 'disabled';

export interface User {
  id: number;
  name: string;
  email: string;
  createdAt: string;
  emailVerified: boolean;
}

export interface ClientConfig {
  emailEnabled: boolean;
}

export interface Link {
  id: number;
  code: string;
  shortUrl: string;
  originalUrl: string;
  title: string | null;
  customAlias: boolean;
  active: boolean;
  status: LinkStatus;
  createdAt: string;
  updatedAt: string;
  expiresAt: string | null;
  clickCount: number;
  lastClickedAt: string | null;
  passwordProtected: boolean;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface DailyPoint {
  date: string;
  clicks: number;
  visitors: number;
}

export interface Breakdown {
  label: string;
  value: number;
}

export interface LinkAnalytics {
  link: Link;
  days: number;
  timezone: string;
  totalClicks: number;
  clicks: number;
  visitors: number;
  series: DailyPoint[];
  referrers: Breakdown[];
  browsers: Breakdown[];
  operatingSystems: Breakdown[];
  devices: Breakdown[];
}

export interface Overview {
  totalLinks: number;
  activeLinks: number;
  totalClicks: number;
  days: number;
  timezone: string;
  clicks: number;
  visitors: number;
  series: DailyPoint[];
  topLinks: Link[];
  referrers: Breakdown[];
  devices: Breakdown[];
}

export interface CreateLinkInput {
  url: string;
  alias?: string;
  title?: string;
  expiresAt?: string | null;
  password?: string;
}

export interface UpdateLinkInput {
  url: string;
  alias?: string;
  title?: string;
  expiresAt: string | null;
  active: boolean;
  /** Sets a new visitor password; omit to keep the current setting. */
  password?: string;
  removePassword?: boolean;
}

export type LinkSort = 'newest' | 'oldest' | 'clicks' | 'recent' | 'alias';
export type LinkStatusFilter = 'all' | LinkStatus;
