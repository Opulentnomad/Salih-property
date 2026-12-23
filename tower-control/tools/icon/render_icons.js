// Rasterises the SVGs written by gen_icon.py with Playwright/Chromium.
// Usage (from tower-control/): node tools/icon/render_icons.js
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..', '..');
const build = path.join(__dirname, 'build');
const res = path.join(root, 'app', 'src', 'main', 'res');
const densities = { mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 };

async function render(page, svgFile, size, outFile) {
  const svg = fs.readFileSync(path.join(build, svgFile), 'utf8').replace('width="512" height="512"', `width="${size}" height="${size}"`);
  await page.setViewportSize({ width: size, height: size });
  await page.setContent(`<html><body style="margin:0;background:transparent">${svg}</body></html>`);
  const el = await page.$('svg');
  await el.screenshot({ path: outFile, omitBackground: true });
}

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ deviceScaleFactor: 1 });
  for (const [d, size] of Object.entries(densities)) {
    const dir = path.join(res, `mipmap-${d}`);
    fs.mkdirSync(dir, { recursive: true });
    await render(page, 'legacy_square.svg', size, path.join(dir, 'ic_launcher.png'));
    await render(page, 'legacy_round.svg', size, path.join(dir, 'ic_launcher_round.png'));
  }
  const exportDir = path.join(root, 'icon-export');
  fs.mkdirSync(exportDir, { recursive: true });
  await render(page, 'icon_512.svg', 512, path.join(exportDir, 'ic_launcher_512.png'));
  // Legibility previews at 48dp (mdpi 48px and xxhdpi 144px) with a round mask.
  await render(page, 'legacy_round.svg', 48, path.join(build, 'preview_48.png'));
  await render(page, 'legacy_round.svg', 144, path.join(build, 'preview_144.png'));
  await browser.close();
  console.log('icons rendered');
})();
