import { describe, expect, it } from 'vitest';
import { formatDay, fromDateTimeLocal, timeAgo, toDateTimeLocal } from './format';

describe('format helpers', () => {
  it('round-trips datetime-local values through ISO instants', () => {
    const iso = fromDateTimeLocal('2030-05-06T07:08')!;
    expect(new Date(iso).getFullYear()).toBe(2030);
    expect(toDateTimeLocal(iso)).toBe('2030-05-06T07:08');
    expect(fromDateTimeLocal('')).toBeNull();
    expect(toDateTimeLocal(null)).toBe('');
  });

  it('formats calendar days without timezone shifting', () => {
    expect(formatDay('2026-01-01', { year: 'numeric', month: '2-digit', day: '2-digit' })).toContain('2026');
    expect(formatDay('2026-01-01', { day: 'numeric' })).toBe('1');
  });

  it('describes relative times', () => {
    const now = Date.parse('2026-06-01T12:00:00Z');
    expect(timeAgo('2026-06-01T11:59:50Z', now)).toBe('just now');
    expect(timeAgo('2026-06-01T09:00:00Z', now)).toBe('3 hours ago');
    expect(timeAgo('2026-05-30T12:00:00Z', now)).toBe('2 days ago');
  });
});
