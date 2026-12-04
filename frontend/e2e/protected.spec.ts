import { expect, test } from '@playwright/test';
import { register } from './helpers';

test('password-protected links ask visitors for the password', async ({ page, browser, baseURL }) => {
  await register(page);
  const alias = `secret-${Date.now().toString(36)}`;
  await page.getByRole('button', { name: 'New link' }).first().click();
  await page.getByLabel('Destination URL').fill('https://example.com/secret-plans');
  await page.getByLabel('Custom alias').fill(alias);
  await page.getByLabel('Require a password').check();
  await page.getByLabel('Password', { exact: true }).fill('open-sesame');
  await page.getByRole('button', { name: 'Create link' }).click();
  await expect(page.getByRole('img', { name: 'Password protected' }).first()).toBeVisible();

  const visitorContext = await browser.newContext({ baseURL });
  const visitor = await visitorContext.newPage();
  await visitor.route('https://example.com/**', (route) =>
    route.fulfill({ contentType: 'text/html', body: '<h1>Secret plans</h1>' }),
  );
  await visitor.goto(`/${alias}`);
  await expect(visitor).toHaveURL(new RegExp(`/unlock/${alias}$`));
  await expect(visitor.getByRole('heading', { name: 'This link is password protected' })).toBeVisible();

  await visitor.getByLabel('Password').fill('wrong-guess');
  await visitor.getByRole('button', { name: 'Continue' }).click();
  await expect(visitor.getByText('Incorrect password. Please try again.')).toBeVisible();

  await visitor.getByLabel('Password').fill('open-sesame');
  await visitor.getByRole('button', { name: 'Continue' }).click();
  await expect(visitor).toHaveURL('https://example.com/secret-plans');
  await expect(visitor.getByRole('heading', { name: 'Secret plans' })).toBeVisible();
  await visitorContext.close();
});
