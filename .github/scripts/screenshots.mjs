// Renders the web build in headless Chromium and saves screenshots of every screen in both
// themes, plus short play-throughs: the first street's guide, a tap mid-animation, hints,
// the stuck nudge, the win, and a locked street.
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync } from 'node:fs';

const base = process.argv[2] ?? 'http://localhost:8080/index.html';
const out = process.argv[3] ?? 'shots';
mkdirSync(out, { recursive: true });

const browser = await chromium.launch();
const log = [];

async function newPage(viewport = { width: 480, height: 880 }) {
  const page = await browser.newPage({ viewport });
  page.on('console', (m) => log.push(`[${m.type()}] ${m.text()}`));
  page.on('pageerror', (e) => log.push(`[pageerror] ${e.message}`));
  return page;
}

let page = await newPage();
async function open(screen, theme = 'dark') {
  const t0 = Date.now();
  await page.goto(`${base}?screen=${screen}&theme=${theme}`);
  await page.waitForTimeout(5000);
  return Date.now() - t0;
}

const screens = ['home', 'streets', 'street-1', 'street-4', 'street-11', 'street-14', 'street-20', 'daily', 'workshop', 'settings', 'learn'];
for (const s of screens) {
  await open(s, 'dark');
  await page.screenshot({ path: `${out}/${s}.png` });
}
for (const s of screens) {
  await open(s, 'light');
  await page.screenshot({ path: `${out}/light-${s}.png` });
}

const key = async (k, wait = 300) => { await page.keyboard.press(k); await page.waitForTimeout(wait); };

// Street 1: the guide ring pulses on the lantern to tap.
await open('street-1');
await page.screenshot({ path: `${out}/onboard-guide.png` });

// Street 4 (#oo / ooo). Answer: tap (0,1) then (1,2).
await open('street-4');
await page.mouse.click(240, 60);
// H opens the hint menu; pick Small hint, then Idea.
await key('h'); await page.screenshot({ path: `${out}/play-hint-menu.png` });
await page.mouse.click(240, 380); await page.waitForTimeout(400);
await page.mouse.click(240, 60);
await page.screenshot({ path: `${out}/play-hint1.png` });
await key('h'); await page.mouse.click(240, 441); await page.waitForTimeout(400);
await page.mouse.click(240, 60);
await page.screenshot({ path: `${out}/play-hint2.png` });
await key('ArrowRight'); await key('ArrowRight');
await page.keyboard.press('Space'); await page.waitForTimeout(90);
await page.screenshot({ path: `${out}/play-tap-feedback.png` });
await page.waitForTimeout(700);
await page.screenshot({ path: `${out}/play-tap1.png` });
await key('ArrowDown'); await key('ArrowRight');
await page.keyboard.press('Space'); await page.waitForTimeout(550);
await page.screenshot({ path: `${out}/play-win-wave.png` });
await page.waitForTimeout(2000);
await page.screenshot({ path: `${out}/play-solved.png` });

// Two restarts on a fresh street offer a hint.
await open('street-5');
await page.mouse.click(240, 60);
await key('ArrowRight'); await key('Space'); await key('r');
await key('Space'); await key('r', 800);
await page.screenshot({ path: `${out}/play-stuck-nudge.png` });

// A locked street explains itself instead of doing nothing. Fresh progress first, so
// street 4 is still locked.
await page.evaluate(() => localStorage.clear());
await open('streets');
await page.mouse.click(68, 310);
await page.waitForTimeout(600);
await page.screenshot({ path: `${out}/streets-locked-tap.png` });

// A small phone, to check tap targets and wrapping.
await page.close();
page = await newPage({ width: 360, height: 740 });
for (const s of ['home', 'street-19', 'settings']) {
  await open(s);
  await page.screenshot({ path: `${out}/small-${s}.png` });
}

// Load time to first paint of the game, for the cold-start budget.
const timing = await page.evaluate(() => JSON.stringify(performance.getEntriesByType('navigation')[0]?.toJSON() ?? {}));
log.push(`[timing] ${timing}`);

writeFileSync(`${out}/console.txt`, log.join('\n') + '\n');
await browser.close();
