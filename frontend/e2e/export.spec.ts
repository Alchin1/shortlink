import { readFile } from 'node:fs/promises';
import { expect, test } from '@playwright/test';
import { register, visitShortLink } from './helpers';

test('analytics can be downloaded as CSV', async ({ page }) => {
  await register(page);
  const alias = `csv-${Date.now().toString(36)}`;
  await page.getByRole('button', { name: 'New link' }).first().click();
  const dialog = page.getByRole('dialog', { name: 'Create a short link' });
  await dialog.getByLabel('Destination URL').fill('https://example.com/report');
  await dialog.getByLabel('Custom alias').fill(alias);
  await dialog.getByRole('button', { name: 'Create link' }).click();
  await expect(dialog).toBeHidden();

  await visitShortLink(page, new URL(`/${alias}`, page.url()).toString(), { Referer: 'https://github.com/' });
  await page.getByRole('row').filter({ hasText: alias }).getByRole('link', { name: /analytics/i }).click();
  await expect(page.getByText('github.com')).toBeVisible();

  const [daily] = await Promise.all([page.waitForEvent('download'), page.getByRole('link', { name: 'Daily CSV' }).click()]);
  expect(daily.suggestedFilename()).toBe(`shortlink-${alias}-daily-30d.csv`);
  const dailyCsv = await readFile(await daily.path(), 'utf8');
  expect(dailyCsv.split('\r\n')[0]).toBe('date,clicks,unique_visitors');
  expect(dailyCsv).toMatch(/,1,1\r\n$/);

  const [clicks] = await Promise.all([page.waitForEvent('download'), page.getByRole('link', { name: 'Clicks CSV' }).click()]);
  const clicksCsv = await readFile(await clicks.path(), 'utf8');
  expect(clicksCsv).toContain(',github.com,Chrome,Windows,Desktop');
});
