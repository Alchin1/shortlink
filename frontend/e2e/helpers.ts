import { expect, type Page } from '@playwright/test';

export const PASSWORD = 'e2e-password-42';
export const CHROME_UA =
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36';

export function uniqueEmail() {
  return `e2e-${Date.now()}-${Math.random().toString(36).slice(2, 7)}@example.com`;
}

export async function register(page: Page, name = 'Erin Tester') {
  const email = uniqueEmail();
  await page.goto('/register');
  await page.getByLabel('Name').fill(name);
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password', { exact: true }).fill(PASSWORD);
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole('heading', { name: `Welcome back, ${name.split(' ')[0]}` })).toBeVisible();
  return email;
}

/** Follows a short link the way a browser would, without leaving the test origin. */
export async function visitShortLink(page: Page, shortUrl: string, headers: Record<string, string> = {}) {
  const response = await page.request.get(shortUrl, { maxRedirects: 0, headers: { 'User-Agent': CHROME_UA, ...headers } });
  return response;
}
