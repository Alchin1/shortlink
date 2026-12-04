import { describe, expect, it } from 'vitest';
import { contrastRatio, DEFAULT_QR_STYLE, QR_PRESETS, qrStyleParams, qrStyleProblem } from './qr';
import { qrUrl } from './api';

describe('qr styling', () => {
  it('computes WCAG contrast', () => {
    expect(contrastRatio('#000000', '#ffffff')).toBeCloseTo(21, 0);
    expect(contrastRatio('#777777', '#888888')).toBeLessThan(1.5);
  });

  it('accepts every preset and rejects unscannable combinations', () => {
    for (const preset of QR_PRESETS) expect(qrStyleProblem(preset)).toBeNull();
    expect(qrStyleProblem({ fg: '#ffffff', bg: '#000000' })).toMatch(/darker/);
    expect(qrStyleProblem({ fg: '#9ca3af', bg: '#ffffff' })).toMatch(/too similar/);
    expect(qrStyleProblem({ fg: 'red', bg: '#ffffff' })).toMatch(/valid/);
  });

  it('only sends options that differ from the defaults', () => {
    expect(qrStyleParams(DEFAULT_QR_STYLE)).toEqual({});
    expect(qrStyleParams({ fg: '#065F46', bg: '#ffffff', margin: 4, ecc: 'H' })).toEqual({ fg: '065f46', margin: '4', ecc: 'H' });
  });

  it('adds style options to QR URLs', () => {
    const url = new URL(qrUrl('abc', 'png', { size: 1024, download: true, style: { ...DEFAULT_QR_STYLE, fg: '#1e3a8a' } }), 'http://x');
    expect(url.pathname).toBe('/api/qr/abc');
    expect(url.searchParams.get('fg')).toBe('1e3a8a');
    expect(url.searchParams.get('size')).toBe('1024');
    expect(url.searchParams.get('download')).toBe('true');
  });
});
