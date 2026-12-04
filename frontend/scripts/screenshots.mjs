// Captures README screenshots from a running local instance (default http://localhost:8080).
// It creates a demo account and real links, then sends real redirect requests with a few
// different browsers and referrers, so every number in the screenshots comes from actual clicks.
// Usage: node scripts/screenshots.mjs [baseUrl]
import { chromium, request } from '@playwright/test';

const BASE = process.argv[2] ?? 'http://localhost:8080';
const OUT = new URL('../../docs/screenshots/', import.meta.url).pathname;
const email = `demo-${Date.now()}@example.com`;
const password = 'demo-password-42';

const agents = {
  chromeWin: 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
  safariMac: 'Mozilla/5.0 (Macintosh; Intel Mac OS X 14_5) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Safari/605.1.15',
  iphone: 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1',
  android: 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36',
  firefox: 'Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:133.0) Gecko/20100101 Firefox/133.0',
};
const referrers = [undefined, 'https://www.linkedin.com/feed/', 'https://news.ycombinator.com/item?id=1', 'https://github.com/Alchin1/shortlink', 'https://www.google.com/'];

const api = await request.newContext({ baseURL: BASE });
const browser = await chromium.launch();

async function shot(page, name) {
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${OUT}${name}.png` });
  console.log('saved', name);
}

try {
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2, colorScheme: 'light' });
  const page = await ctx.newPage();

  await page.goto(`${BASE}/`);
  await page.getByLabel('Long URL').fill('https://github.com/Alchin1/shortlink/blob/main/README.md');
  await page.getByRole('button', { name: 'Shorten' }).click();
  await page.getByTestId('short-url').waitFor();
  await shot(page, 'landing-light');

  await page.goto(`${BASE}/register`);
  await page.getByLabel('Name').fill('Alex Morgan');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Create account' }).click();
  await page.waitForURL('**/dashboard');

  const links = [
    { url: 'https://github.com/Alchin1/shortlink', alias: 'shortlink-repo', title: 'Project repository' },
    { url: 'https://example.com/blog/2026/launch-announcement', alias: 'launch', title: 'Launch announcement' },
    { url: 'https://example.com/events/meetup?utm_source=qr', alias: 'meetup-qr', title: 'Meetup poster QR' },
    { url: 'https://example.com/docs/getting-started', title: 'Getting started guide' },
  ];
  const created = [];
  for (const link of links) {
    const res = await page.request.post(`${BASE}/api/links`, {
      data: link,
      headers: { 'X-XSRF-TOKEN': (await ctx.cookies()).find((c) => c.name === 'XSRF-TOKEN')?.value ?? '' },
    });
    created.push(await res.json());
  }

  // Real redirects with varied clients. Counts differ per link.
  const plan = [14, 9, 6, 3];
  const agentList = Object.values(agents);
  let n = 0;
  for (const [i, link] of created.entries()) {
    for (let k = 0; k < plan[i]; k++, n++) {
      const headers = { 'User-Agent': agentList[n % agentList.length] };
      const ref = referrers[(n * 3) % referrers.length];
      if (ref) headers.Referer = ref;
      await api.get(`/${link.code}`, { maxRedirects: 0, headers });
    }
  }
  await page.waitForTimeout(1500);

  await page.goto(`${BASE}/dashboard`);
  await shot(page, 'dashboard-light');

  await page.goto(`${BASE}/links/${created[0].id}?days=7`);
  await shot(page, 'analytics-light');

  await page.getByRole('radio', { name: 'Dark' }).first().click();
  await shot(page, 'analytics-dark');
  await page.goto(`${BASE}/dashboard`);
  await shot(page, 'dashboard-dark');
  await page.goto(`${BASE}/`);
  await shot(page, 'landing-dark');
  await page.getByRole('radio', { name: 'Light' }).first().click();
  await ctx.close();

  const mobile = await browser.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 3, isMobile: true, hasTouch: true });
  const m = await mobile.newPage();
  await m.goto(`${BASE}/`);
  await shot(m, 'landing-mobile');
  await mobile.close();
} finally {
  await browser.close();
  await api.dispose();
}
