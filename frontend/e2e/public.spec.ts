import { expect, test } from '@playwright/test';
import { visitShortLink } from './helpers';

test('visitor shortens a URL without an account and the redirect works', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Short links that show you');
  await expect(page.getByText('© 2026 Shortlink. Created by Alchin Daryabarijavad.')).toBeVisible();

  await page.getByLabel('Long URL').fill('example.org/some/very/long/path?utm_source=e2e');
  await page.getByRole('button', { name: 'Shorten' }).click();

  const shortUrl = page.getByTestId('short-url');
  await expect(shortUrl).toBeVisible();
  const href = (await shortUrl.getAttribute('href'))!;
  expect(href).toMatch(/\/[A-Za-z0-9]{7}$/);

  await page.getByRole('button', { name: 'Copy link' }).click();
  await expect(page.getByRole('button', { name: 'Copied' })).toBeVisible();
  expect(await page.evaluate(() => navigator.clipboard.readText())).toBe(href);

  const qr = page.getByRole('img', { name: /QR code for short link/ });
  await expect(qr).toBeVisible();
  expect(await qr.evaluate((img: HTMLImageElement) => img.naturalWidth)).toBeGreaterThan(0);
  const download = await page.request.get(await page.getByRole('link', { name: 'PNG' }).getAttribute('href') as string);
  expect(download.headers()['content-type']).toBe('image/png');

  const redirect = await visitShortLink(page, href);
  expect(redirect.status()).toBe(302);
  expect(redirect.headers()['location']).toBe('https://example.org/some/very/long/path?utm_source=e2e');
});

test('invalid and unsafe URLs are explained', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Long URL').fill('javascript:alert(1)');
  await page.getByRole('button', { name: 'Shorten' }).click();
  await expect(page.getByRole('alert')).toHaveText('Only http:// and https:// URLs can be shortened.');

  await page.getByLabel('Long URL').fill('http://192.168.1.1/admin');
  await page.getByRole('button', { name: 'Shorten' }).click();
  await expect(page.getByRole('alert')).toContainText('private network');
});

test('unknown short links show a friendly unavailable page', async ({ page }) => {
  const response = await page.goto('/thisDoesNotExist');
  expect(response?.status()).toBe(404);
  await expect(page.getByRole('heading', { name: 'This link is unavailable' })).toBeVisible();
});

test('static pages and navigation work', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name: 'About' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Built to make sharing links');
  await page.getByRole('contentinfo').getByRole('link', { name: 'Privacy Policy' }).click();
  await expect(page.getByRole('heading', { name: 'Privacy Policy', level: 1 })).toBeVisible();
  await page.getByRole('contentinfo').getByRole('link', { name: 'Terms of Service' }).click();
  await expect(page.getByRole('heading', { name: 'Terms of Service', level: 1 })).toBeVisible();
  await page.goto('/dashboard');
  await expect(page).toHaveURL(/\/login\?next=%2Fdashboard/);
});

test('theme toggle switches to dark mode and persists', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('radio', { name: 'Dark' }).first().click();
  await expect(page.locator('html')).toHaveClass(/dark/);
  await page.reload();
  await expect(page.locator('html')).toHaveClass(/dark/);
  await page.getByRole('radio', { name: 'Light' }).first().click();
  await expect(page.locator('html')).not.toHaveClass(/dark/);
});

test('API documentation is available', async ({ page }) => {
  await page.goto('/api/docs');
  await expect(page.getByText('Shortlink API').first()).toBeVisible({ timeout: 15_000 });
});
