import { describe, expect, it } from 'vitest';
import { safeNext } from './RequireAuth';

describe('safeNext', () => {
  it('allows same-site paths only', () => {
    expect(safeNext('/links/5')).toBe('/links/5');
    expect(safeNext(null)).toBe('/dashboard');
    expect(safeNext('https://evil.example')).toBe('/dashboard');
    expect(safeNext('//evil.example')).toBe('/dashboard');
  });
});
