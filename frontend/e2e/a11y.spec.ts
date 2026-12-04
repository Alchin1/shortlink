import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { register, visitShortLink } from './helpers';

async function audit(page: Page, label: string) {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).analyze();
  const summary = results.violations.flatMap((v) =>
    v.nodes.slice(0, 6).map((n) => `${label} | ${v.id} | ${n.target.join(' ')} | ${n.html.slice(0, 140)} | ${(n.failureSummary ?? '').replace(/\s+/g, ' ').slice(0, 220)}`),
  );
  expect(summary, summary.join('\n')).toEqual([]);
}

for (const scheme of ['light', 'dark'] as const) {
  test.describe(`${scheme} mode`, () => {
    test.use({ colorScheme: scheme });

    test(`public pages have no detectable WCAG A/AA violations (${scheme})`, async ({ page }) => {
      for (const path of ['/', '/login', '/register', '/about', '/privacy', '/terms', '/no-such-link', '/forgot-password', '/reset-password?token=x', '/verify-email', '/unlock/abc123']) {
        await page.goto(path);
        await page.waitForLoadState('networkidle');
        await audit(page, `${scheme} ${path}`);
      }
    });

    test(`signed-in pages have no detectable WCAG A/AA violations (${scheme})`, async ({ page }) => {
      await register(page, 'Ally Audit');
      const alias = `a11y-${scheme}-${Date.now().toString(36)}`;
      await page.getByRole('button', { name: 'New link' }).first().click();
      await page.getByLabel('Destination URL').fill('https://example.com/a11y');
      await page.getByLabel('Custom alias').fill(alias);
      await audit(page, `${scheme} create dialog`);
      await page.getByRole('button', { name: 'Create link' }).click();
      await visitShortLink(page, new URL(`/${alias}`, page.url()).toString(), { Referer: 'https://github.com/' });
      await page.reload();
      await page.waitForLoadState('networkidle');
      await audit(page, `${scheme} dashboard`);
      await page.getByRole('row').filter({ hasText: alias }).getByRole('link', { name: /analytics/i }).click();
      await page.waitForLoadState('networkidle');
      await audit(page, `${scheme} analytics`);
      await page.getByRole('button', { name: /QR/ }).first().click();
      await audit(page, `${scheme} QR dialog`);
      await page.keyboard.press('Escape');
      await page.goto('/settings');
      await page.waitForLoadState('networkidle');
      await audit(page, `${scheme} settings`);
    });
  });
}
