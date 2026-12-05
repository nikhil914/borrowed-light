// Renders the web build in headless Chromium and saves screenshots of the main screens,
// plus a short keyboard play-through of street 4.
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync } from 'node:fs';

const base = process.argv[2] ?? 'http://localhost:8080/index.html';
const out = process.argv[3] ?? 'shots';
mkdirSync(out, { recursive: true });

const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 480, height: 880 } });
const log = [];
page.on('console', (m) => log.push(`[${m.type()}] ${m.text()}`));
page.on('pageerror', (e) => log.push(`[pageerror] ${e.message}`));

async function open(screen) {
  await page.goto(`${base}?screen=${screen}`);
  await page.waitForTimeout(5000);
}

for (const s of ['home', 'streets', 'street-1', 'street-4', 'street-11', 'street-14', 'street-20', 'daily', 'workshop', 'settings']) {
  await open(s);
  await page.screenshot({ path: `${out}/${s}.png` });
}

// Street 4 (#oo / ooo). Answer: tap (0,1) then (1,2).
await open('street-4');
await page.mouse.click(240, 870);
const key = async (k, wait = 300) => { await page.keyboard.press(k); await page.waitForTimeout(wait); };
await key('h'); await page.screenshot({ path: `${out}/play-hint1.png` });
await key('h'); await page.screenshot({ path: `${out}/play-hint2.png` });
await key('ArrowRight'); await key('ArrowRight'); await key('Space', 800);
await page.screenshot({ path: `${out}/play-tap1.png` });
await key('ArrowDown'); await key('ArrowRight'); await key('Space', 2500);
await page.screenshot({ path: `${out}/play-solved.png` });

writeFileSync(`${out}/console.txt`, log.join('\n') + '\n');
await browser.close();
