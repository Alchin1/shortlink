import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ShortenForm } from './ShortenForm';
import { jsonResponse, mockFetch, renderWithProviders } from '../test/utils';
import type { Link } from '../lib/types';

const created: Link = {
  id: 1,
  code: 'aB3dE5f',
  shortUrl: 'http://localhost/aB3dE5f',
  originalUrl: 'https://example.com/very/long',
  title: null,
  customAlias: false,
  active: true,
  status: 'active',
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
  expiresAt: null,
  clickCount: 0,
  lastClickedAt: null,
  passwordProtected: false,
};

describe('ShortenForm', () => {
  it('validates input before calling the API', async () => {
    const fetchMock = mockFetch(() => jsonResponse(201, created));
    renderWithProviders(<ShortenForm user={null} />);
    await userEvent.type(screen.getByLabelText('Long URL'), 'javascript:alert(1)');
    await userEvent.click(screen.getByRole('button', { name: /shorten/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Only http:// and https:// URLs can be shortened.');
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('creates a link, normalizes the URL and shows the result with QR code', async () => {
    const fetchMock = mockFetch(() => jsonResponse(201, created));
    renderWithProviders(<ShortenForm user={null} />);
    await userEvent.type(screen.getByLabelText('Long URL'), 'example.com/very/long');
    await userEvent.click(screen.getByRole('button', { name: /shorten/i }));

    expect(await screen.findByTestId('short-url')).toHaveTextContent('localhost/aB3dE5f');
    const body = JSON.parse(String(fetchMock.mock.calls[0]![1]!.body));
    expect(body.url).toBe('https://example.com/very/long');
    expect(screen.getByRole('img', { name: /qr code/i })).toHaveAttribute('src', '/api/qr/aB3dE5f?format=svg');
    expect(screen.getByRole('link', { name: /png/i })).toHaveAttribute('href', '/api/qr/aB3dE5f?format=png&size=1024&download=true');
    expect(screen.getByRole('link', { name: /track clicks/i })).toHaveAttribute('href', '/register');
    expect(screen.getByLabelText('Long URL')).toHaveValue('');
  });

  it('shows server-side errors', async () => {
    mockFetch(() => jsonResponse(400, { message: 'Links to local or private network addresses are not allowed.' }));
    renderWithProviders(<ShortenForm user={null} />);
    await userEvent.type(screen.getByLabelText('Long URL'), 'http://10.0.0.1.example');
    await userEvent.click(screen.getByRole('button', { name: /shorten/i }));
    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('private network'));
  });

  it('only enables custom aliases for signed-in users', async () => {
    const { unmount } = renderWithProviders(<ShortenForm user={null} />);
    await userEvent.click(screen.getByRole('button', { name: /custom alias/i }));
    expect(screen.getByLabelText(/custom alias/i)).toBeDisabled();
    unmount();

    renderWithProviders(<ShortenForm user={{ id: 1, name: 'Ada', email: 'a@e.com', createdAt: '', emailVerified: true }} />);
    await userEvent.click(screen.getByRole('button', { name: /custom alias/i }));
    expect(screen.getByLabelText(/custom alias/i)).toBeEnabled();
  });
});
