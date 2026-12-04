import { afterEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router';
import { ForgotPasswordPage, ResetPasswordPage, VerifyEmailPage } from './AccountRecovery';
import { jsonResponse, mockFetch, renderWithProviders } from '../test/utils';

afterEach(() => vi.restoreAllMocks());

describe('account recovery pages', () => {
  it('requests a reset link and shows a neutral confirmation', async () => {
    const fetchMock = mockFetch(() => new Response(null, { status: 202 }));
    renderWithProviders(<ForgotPasswordPage />);
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'kim@example.com' } });
    fireEvent.click(screen.getByRole('button', { name: 'Send reset link' }));
    expect(await screen.findByRole('heading', { name: 'Check your inbox' })).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[0];
    expect(String(url)).toBe('/api/auth/forgot-password');
    expect(JSON.parse(String(init?.body))).toEqual({ email: 'kim@example.com' });
  });

  it('validates and submits the new password with the token from the link', async () => {
    const fetchMock = mockFetch(() => new Response(null, { status: 204 }));
    renderWithProviders(
      <Routes>
        <Route path="/reset-password" element={<ResetPasswordPage />} />
      </Routes>,
      { route: '/reset-password?token=abc123' },
    );
    fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'Update password' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Use at least 8 characters.');
    expect(fetchMock).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'better-pass-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Update password' }));
    expect(await screen.findByRole('heading', { name: 'Password updated' })).toBeInTheDocument();
    expect(JSON.parse(String(fetchMock.mock.calls[0][1]?.body))).toEqual({ token: 'abc123', password: 'better-pass-1' });
  });

  it('shows the server message for an expired reset link', async () => {
    mockFetch(() => jsonResponse(400, { status: 400, message: 'This reset link is invalid or has expired. Please request a new one.' }));
    renderWithProviders(
      <Routes>
        <Route path="/reset-password" element={<ResetPasswordPage />} />
      </Routes>,
      { route: '/reset-password?token=old' },
    );
    fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'better-pass-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Update password' }));
    expect(await screen.findByRole('link', { name: 'Request a new link' })).toBeInTheDocument();
  });

  it('verifies the email once on load', async () => {
    const fetchMock = mockFetch((url) =>
      url === '/api/auth/verify-email'
        ? jsonResponse(200, { id: 1, name: 'Kim', email: 'kim@example.com', createdAt: '2026-01-01T00:00:00Z', emailVerified: true })
        : jsonResponse(401, { status: 401, message: 'no' }),
    );
    renderWithProviders(
      <Routes>
        <Route path="/verify-email" element={<VerifyEmailPage />} />
      </Routes>,
      { route: '/verify-email?token=tok' },
    );
    expect(await screen.findByRole('heading', { name: 'Email confirmed' })).toBeInTheDocument();
    await waitFor(() => expect(fetchMock.mock.calls.filter(([u]) => String(u) === '/api/auth/verify-email')).toHaveLength(1));
  });
});
