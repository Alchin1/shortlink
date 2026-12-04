import { expect, test } from '@playwright/test';
import { register } from './helpers';

test('mobile navigation menu and dashboard cards', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Open menu' }).click();
  await page.locator('#mobile-menu').getByRole('link', { name: 'About' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Built to make sharing links');

  await register(page, 'Mo Bile');
  await page.getByRole('button', { name: 'New link' }).click();
  const dialog = page.getByRole('dialog', { name: 'Create a short link' });
  await dialog.getByLabel('Destination URL').fill('https://example.com/mobile');
  await dialog.getByRole('button', { name: 'Create link' }).click();
  await expect(page.locator('ul li').filter({ hasText: 'example.com/mobile' })).toBeVisible();
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(0);
});
