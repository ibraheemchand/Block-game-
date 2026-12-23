// Rasterises the icon atlas and the nine-patch sheet. Usage: node tools/make_ui.js (needs playwright)
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..');
const icons = ['play', 'pause', 'settings', 'trophy', 'chart-column', 'palette', 'calendar-days', 'gift',
  'lock', 'chevron-left', 'volume-2', 'music', 'vibrate', 'rotate-ccw', 'house', 'star',
  'check', 'timer', 'hammer', 'info', 'gem', 'shield', 'x', 'sparkles',
  'flame', 'infinity', 'circle-help', 'gauge', 'eye', 'clapperboard', 'crown', 'grid-3x3'];
const solid = new Set(['play', 'star', 'flame', 'crown']);
(async () => {
  const b = await chromium.launch();
  const page = await b.newPage({ viewport: { width: 1024, height: 512 } });
  let html = '<body style="margin:0;background:transparent">';
  icons.forEach((n, i) => {
    let s = fs.readFileSync(path.join(__dirname, 'icons', n + '.svg'), 'utf8').replace(/<!--.*?-->/gs, '');
    s = s.replace(/width="24"/, 'width="104"').replace(/height="24"/, 'height="104"').replaceAll('currentColor', '#fff')
      .replace('stroke-width="2"', 'stroke-width="2.2"');
    if (solid.has(n)) s = s.replace('fill="none"', 'fill="#fff"');
    html += `<div style="position:absolute;left:${(i % 8) * 128 + 12}px;top:${(i >> 3) * 128 + 12}px">${s}</div>`;
  });
  await page.setContent(html);
  await page.screenshot({ path: path.join(root, 'assets/tex/icons.png'), omitBackground: true });
  // Nine-patch sheet, 128 px tiles, white. fill 52 / fill 28 / soft shadow / outline 52 / sheen 52 / sheen 28
  await page.setViewportSize({ width: 512, height: 512 });
  const tile = (i, css, inner = '') => `<div style="position:absolute;left:${(i % 4) * 128}px;top:${(i >> 2) * 128}px;width:128px;height:128px;overflow:hidden"><div style="position:absolute;box-sizing:border-box;${css}">${inner}</div></div>`;
  const full = 'left:2px;top:2px;width:124px;height:124px;';
  await page.setContent('<body style="margin:0;background:transparent">'
    + tile(0, full + 'border-radius:52px;background:#fff')
    + tile(1, full + 'border-radius:28px;background:#fff')
    + tile(2, 'left:28px;top:28px;width:72px;height:72px;border-radius:34px;box-shadow:0 0 26px 2px #fff,0 0 0 1px #fff;background:#fff')
    + tile(3, full + 'border-radius:52px;border:3px solid #fff')
    + tile(4, full + 'border-radius:52px;box-shadow:inset 0 3px 1px rgba(255,255,255,.95)')
    + tile(5, full + 'border-radius:28px;box-shadow:inset 0 3px 1px rgba(255,255,255,.95)')
    + tile(6, full + 'border-radius:52px;box-shadow:inset 0 -8px 3px rgba(255,255,255,1)')
    + tile(7, full + 'border-radius:28px;box-shadow:inset 0 -7px 3px rgba(255,255,255,1)')
    + tile(8, full + 'border-radius:50%;background:#fff'));
  await page.screenshot({ path: path.join(root, 'assets/tex/ui.png'), omitBackground: true });
  await b.close();
})();
