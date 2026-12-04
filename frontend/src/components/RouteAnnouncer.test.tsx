import { describe, expect, it, vi } from 'vitest';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { Link, MemoryRouter, Route, Routes } from 'react-router';
import { RouteAnnouncer } from './RouteAnnouncer';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

function Page({ title }: { title: string }) {
  useDocumentTitle(title);
  return <h1>{title}</h1>;
}

describe('RouteAnnouncer', () => {
  it('moves focus to main content and announces the new title after navigation', () => {
    vi.useFakeTimers();
    render(
      <MemoryRouter initialEntries={['/']}>
        <nav>
          <Link to="/about">About</Link>
        </nav>
        <main id="main" tabIndex={-1}>
          <Routes>
            <Route path="/" element={<Page title="Home" />} />
            <Route path="/about" element={<Page title="About" />} />
          </Routes>
        </main>
        <RouteAnnouncer />
      </MemoryRouter>,
    );
    const announcer = screen.getByTestId('route-announcer');
    act(() => vi.advanceTimersByTime(200));
    expect(announcer).toHaveTextContent('', { normalizeWhitespace: true });

    const link = screen.getByRole('link', { name: 'About' });
    link.focus();
    fireEvent.click(link);
    act(() => vi.advanceTimersByTime(200));
    expect(announcer).toHaveTextContent('About');
    expect(document.activeElement).toBe(document.getElementById('main'));
    vi.useRealTimers();
  });
});
