import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { Footer } from './Layout';
import { renderWithProviders } from '../test/utils';

describe('Footer', () => {
  it('shows the required attribution', () => {
    renderWithProviders(<Footer />);
    expect(screen.getByText('© 2026 Shortlink. Created by Alchin Daryabarijavad.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Privacy Policy' })).toHaveAttribute('href', '/privacy');
    expect(screen.getByRole('link', { name: 'Terms of Service' })).toHaveAttribute('href', '/terms');
  });
});
