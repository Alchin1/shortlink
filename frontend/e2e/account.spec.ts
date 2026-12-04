import { expect, test } from '@playwright/test';
import { PASSWORD, register, visitShortLink } from './helpers';

test('full link lifecycle: create, track, edit, pause, delete', async ({ page }) => {
  await register(page);
  await expect(page.getByText('No links yet')).toBeVisible();

  const alias = `e2e-${Date.now().toString(36)}`;
  await page.getByRole('button', { name: 'New link' }).click();
  const dialog = page.getByRole('dialog', { name: 'Create a short link' });
  await dialog.getByLabel('Destination URL').fill('https://example.com/launch');
  await dialog.getByLabel('Custom alias').fill(alias);
  await dialog.getByLabel('Title').fill('Launch post');
  await dialog.getByRole('button', { name: 'Create link' }).click();
  await expect(dialog).toBeHidden();

  const row = page.getByRole('row').filter({ hasText: alias });
  await expect(row).toBeVisible();
  await expect(row.getByText('Active')).toBeVisible();

  // Duplicate alias is rejected inline.
  await page.getByRole('button', { name: 'New link' }).click();
  await dialog.getByLabel('Destination URL').fill('https://example.com/other');
  await dialog.getByLabel('Custom alias').fill(alias);
  await dialog.getByRole('button', { name: 'Create link' }).click();
  await expect(dialog.getByText(/already taken/)).toBeVisible();
  await dialog.getByRole('button', { name: 'Cancel' }).click();

  // Real clicks show up in analytics (one bot visit is ignored).
  const shortUrl = new URL(`/${alias}`, page.url()).toString();
  expect((await visitShortLink(page, shortUrl, { Referer: 'https://news.ycombinator.com/item?id=1' })).status()).toBe(302);
  expect((await visitShortLink(page, shortUrl, { 'User-Agent': 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 Version/17.5 Mobile/15E148 Safari/604.1' })).status()).toBe(302);
  expect((await visitShortLink(page, shortUrl, { 'User-Agent': 'Googlebot/2.1' })).status()).toBe(302);

  await row.getByRole('link', { name: `Analytics for ${alias}` }).click();
  await expect(page).toHaveURL(/\/links\/\d+$/);
  await expect(page.getByRole('heading', { level: 1 })).toContainText(alias);
  await expect(async () => {
    await page.reload();
    await expect(page.getByText('All-time clicks').locator('..').locator('..').getByText('2', { exact: true })).toBeVisible({ timeout: 1000 });
  }).toPass({ timeout: 10_000 });
  await expect(page.getByText('news.ycombinator.com')).toBeVisible();
  await expect(page.getByText('Mobile', { exact: true })).toBeVisible();

  await page.getByRole('button', { name: 'Table' }).click();
  await expect(page.getByRole('table')).toContainText('Unique visitors');

  // Edit destination: the next redirect uses it.
  await page.getByRole('button', { name: `Edit ${alias}` }).click();
  const edit = page.getByRole('dialog', { name: 'Edit link' });
  await edit.getByLabel('Destination URL').fill('https://example.com/launch-v2');
  await edit.getByRole('button', { name: 'Save changes' }).click();
  await expect(edit).toBeHidden();
  expect((await visitShortLink(page, shortUrl)).headers()['location']).toBe('https://example.com/launch-v2');

  // Pause: visitors get 410.
  await page.getByRole('button', { name: `Pause ${alias}` }).click();
  await expect(page.getByText('Disabled')).toBeVisible();
  expect((await visitShortLink(page, shortUrl)).status()).toBe(410);
  await page.getByRole('button', { name: `Resume ${alias}` }).click();
  await expect(page.getByText('Active', { exact: true })).toBeVisible();

  // Delete from the analytics page returns to the dashboard.
  await page.getByRole('button', { name: `Delete ${alias}` }).click();
  await page.getByRole('dialog', { name: 'Delete this link?' }).getByRole('button', { name: 'Delete link' }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByText('No links yet')).toBeVisible();
  expect((await visitShortLink(page, shortUrl)).status()).toBe(404);
});

test('search, filter and sort the link list', async ({ page }) => {
  await register(page);
  for (const [url, title] of [
    ['https://docs.example.com/guide', 'Docs guide'],
    ['https://shop.example.com/sale', 'Shop sale'],
    ['https://blog.example.com/post', 'Blog post'],
  ]) {
    await page.getByRole('button', { name: 'New link' }).click();
    const dialog = page.getByRole('dialog', { name: 'Create a short link' });
    await dialog.getByLabel('Destination URL').fill(url);
    await dialog.getByLabel('Title').fill(title);
    await dialog.getByRole('button', { name: 'Create link' }).click();
    await expect(dialog).toBeHidden();
  }
  const rows = page.locator('tbody tr');
  await expect(rows).toHaveCount(3);

  await page.getByLabel('Search links').fill('shop');
  await expect(rows).toHaveCount(1);
  await expect(rows.first()).toContainText('shop.example.com');
  await expect(page).toHaveURL(/q=shop/);

  await page.getByLabel('Search links').fill('');
  await expect(rows).toHaveCount(3);
  await page.getByLabel('Sort links').selectOption('oldest');
  await expect(rows.first()).toContainText('docs.example.com');

  await page.getByLabel('Filter by status').selectOption('disabled');
  await expect(page.getByText('No links match your filters')).toBeVisible();
  await page.getByRole('button', { name: 'Clear filters' }).click();
  await expect(rows).toHaveCount(3);
});

test('sign out, sign in again and delete the account', async ({ page }) => {
  const email = await register(page, 'Sam Signout');
  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('link', { name: 'Sign in' })).toBeVisible();

  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password', { exact: true }).fill('wrong-password-1');
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('alert')).toHaveText('Invalid email or password.');
  await page.getByLabel('Password', { exact: true }).fill(PASSWORD);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page).toHaveURL(/\/dashboard$/);

  await page.goto('/settings');
  await expect(page.getByText(email, { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Delete account' }).click();
  await page.getByLabel('Confirm with your password').fill(PASSWORD);
  await page.getByRole('button', { name: 'Delete everything' }).click();
  await expect(page).toHaveURL(/\/$/);

  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password', { exact: true }).fill(PASSWORD);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('alert')).toHaveText('Invalid email or password.');
});
