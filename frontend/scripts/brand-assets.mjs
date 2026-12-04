// Renders the social preview image and app icons from HTML/SVG with headless Chromium.
// Usage: node scripts/brand-assets.mjs   (writes into public/)
import { readFile } from 'node:fs/promises';
import { chromium } from '@playwright/test';

const out = new URL('../public/', import.meta.url).pathname;
const logo = await readFile(new URL('../public/favicon.svg', import.meta.url), 'utf8');
// Embedded as a data URL: pages created with setContent cannot load file:// resources.
const fontData = await readFile(new URL('../node_modules/@fontsource-variable/inter/files/inter-latin-wght-normal.woff2', import.meta.url));
const font = `data:font/woff2;base64,${fontData.toString('base64')}`;

const browser = await chromium.launch();
async function render(name, width, height, html) {
  const page = await browser.newPage({ viewport: { width, height } });
  await page.setContent(`<!doctype html><html><head><style>
    @font-face { font-family: Inter; src: url(${font}) format('woff2'); font-weight: 100 900; }
    * { margin: 0; box-sizing: border-box; } body { width: ${width}px; height: ${height}px; font-family: Inter, sans-serif; }
  </style></head><body>${html}</body></html>`);
  await page.evaluate(() => document.fonts.ready);
  await page.screenshot({ path: `${out}${name}`, omitBackground: false });
  await page.close();
  console.log('wrote', name);
}

const icon = (size, pad) =>
  `<div style="width:${size}px;height:${size}px;background:#0b1220;display:flex;align-items:center;justify-content:center">
     <div style="width:${size - pad * 2}px;height:${size - pad * 2}px">${logo.replace('<svg ', '<svg width="100%" height="100%" ')}</div></div>`;

await render('apple-touch-icon.png', 180, 180, icon(180, 0));
await render('icon-192.png', 192, 192, icon(192, 0));
await render('icon-512.png', 512, 512, icon(512, 0));
await render('icon-maskable-512.png', 512, 512, icon(512, 64));

await render('og-image.png', 1200, 630, `
  <div style="position:relative;width:1200px;height:630px;background:#0b1220;color:#fff;padding:80px;overflow:hidden">
    <div style="position:absolute;inset:0;background-image:linear-gradient(rgba(255,255,255,.05) 1px,transparent 1px),linear-gradient(90deg,rgba(255,255,255,.05) 1px,transparent 1px);background-size:48px 48px"></div>
    <div style="position:absolute;right:-160px;top:-160px;width:560px;height:560px;border-radius:50%;background:radial-gradient(circle,rgba(16,185,129,.45),transparent 70%)"></div>
    <div style="position:relative;display:flex;align-items:center;gap:20px">
      <div style="width:72px;height:72px;border-radius:18px;overflow:hidden;box-shadow:0 0 0 2px rgba(255,255,255,.15)">${logo.replace('<svg ', '<svg width="72" height="72" ')}</div>
      <span style="font-size:44px;font-weight:700;letter-spacing:-.02em">Shortlink</span>
    </div>
    <h1 style="position:relative;margin-top:72px;font-size:76px;line-height:1.05;font-weight:800;letter-spacing:-.035em;max-width:900px">
      Short links that show you <span style="color:#34d399">what happens next.</span>
    </h1>
    <p style="position:relative;margin-top:36px;font-size:30px;color:#cbd5e1">Custom aliases · QR codes · privacy-friendly click analytics</p>
  </div>`);

await browser.close();
