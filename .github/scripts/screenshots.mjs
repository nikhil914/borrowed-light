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

// Tonight's street keeps its taps when left, and stays on screen when midnight passes.
// 2026-12-21 is a 3x4 whose answer is (0,1) (0,2) (2,1) (2,2).
await page.close();
const night = await browser.newContext({ viewport: { width: 480, height: 880 }, timezoneId: 'UTC' });
page = await night.newPage();
await page.clock.setFixedTime(new Date('2026-12-21T23:58:00Z'));
await open('daily');
await page.mouse.click(240, 60);
for (const k of ['Space', 'ArrowRight', 'Space', 'ArrowRight', 'Space']) await key(k);
await open('home');
await page.screenshot({ path: `${out}/home-night-half-done.png` });
await open('daily');
await page.screenshot({ path: `${out}/daily-resumed.png` });
await page.mouse.click(240, 60);
for (const k of ['Space', 'ArrowRight', 'ArrowDown', 'ArrowDown', 'Space', 'ArrowRight']) await key(k);
await page.clock.setFixedTime(new Date('2026-12-22T00:01:00Z'));
await key('Space', 2500);
await page.screenshot({ path: `${out}/daily-past-midnight.png` });
await night.close();
page = await newPage();

// A locked street explains itself instead of doing nothing. The new page starts with fresh
// progress, so street 4 is still locked.
await open('streets');
await page.mouse.click(68, 310);
await page.waitForTimeout(600);
await page.screenshot({ path: `${out}/streets-locked-tap.png` });

// Saved progress in web storage, for the screens that only appear later in the game.
async function saved(values, viewport = { width: 480, height: 880 }) {
  const context = await browser.newContext({ viewport });
  await context.addInitScript((v) => {
    if (localStorage.getItem('solved') === null) for (const [k, x] of Object.entries(v)) localStorage.setItem(k, x);
  }, values);
  const p = await context.newPage();
  p.on('pageerror', (e) => log.push(`[pageerror] ${e.message}`));
  return p;
}
const upTo = (n) => Array.from({ length: n }, (_, i) => i + 1);
// Taps [row, column] pairs with the keyboard. The first arrow press only shows the cursor.
async function tapAll(cells) {
  await page.mouse.click(240, 60);
  await key('ArrowRight', 60);
  let [r, c] = [0, 0];
  for (const [y, x] of cells) {
    for (; r < y; r++) await key('ArrowDown', 60);
    for (; r > y; r--) await key('ArrowUp', 60);
    for (; c < x; c++) await key('ArrowRight', 60);
    for (; c > x; c--) await key('ArrowLeft', 60);
    await key('Space', 350);
  }
}
const midway = {
  solved: upTo(18).join(','), hints: '0', lantern: 'rose',
  best_1: '1', best_2: '1', best_3: '2', best_4: '2', best_5: '5', best_6: '3', best_7: '4', best_8: '4', best_9: '9',
  best_10: '7', best_11: '6', best_12: '5', best_13: '6', best_14: '11', best_15: '7', best_16: '5', best_17: '10', best_18: '9',
  dimmest_18: 'true',
};

// Marks on the street list, kept lantern colours, and the hint menu with no hints left.
await page.close();
page = await saved(midway);
for (const theme of ['dark', 'light']) {
  const pre = theme === 'light' ? 'light-' : '';
  await open('streets', theme);
  await page.screenshot({ path: `${out}/${pre}streets-marks.png` });
  await page.mouse.move(240, 600);
  await page.mouse.wheel(0, 700); await page.waitForTimeout(500);
  await page.screenshot({ path: `${out}/${pre}streets-marks-later.png` });
  await open('settings', theme);
  await page.screenshot({ path: `${out}/${pre}settings-lanterns.png` });
}
await open('street-19');
await page.mouse.click(240, 60);
await key('h', 500);
await page.screenshot({ path: `${out}/hint-menu-none-left.png` });

// Street 17 again: the right taps in a bright order, then in the dimmest one.
await open('street-17');
await page.screenshot({ path: `${out}/dimmest-goal.png` });
await tapAll([[1, 5], [1, 0], [0, 4], [0, 3], [0, 2], [2, 0], [2, 5], [0, 1], [3, 3], [3, 2]]);
await page.waitForTimeout(2500);
await page.screenshot({ path: `${out}/dimmest-missed.png` });
await open('street-17');
await tapAll([[2, 0], [3, 2], [3, 3], [2, 5], [1, 5], [0, 4], [0, 1], [1, 0], [0, 2], [0, 3]]);
await page.waitForTimeout(2500);
await page.screenshot({ path: `${out}/dimmest-taken.png` });
await page.context().close();

// The last street of a chapter goes dark, on a small phone too.
for (const [name, viewport] of [['', undefined], ['small-', { width: 360, height: 640 }]]) {
  page = await saved({ solved: '1,2', best_1: '1', best_2: '1', learned: 'true' }, viewport);
  await open('street-3');
  await tapAll([[0, 1], [1, 1]]);
  await page.waitForTimeout(2200);
  await page.screenshot({ path: `${out}/${name}chapter-ending.png` });
  await page.context().close();
}

// "Lend only what you have", from the start to the last lantern.
page = await saved({ solved: upTo(70).join(','), litOnly: 'true' });
await open('street-3');
await page.screenshot({ path: `${out}/lend-start.png` });
await tapAll([[0, 0], [0, 2], [0, 1]]);
await page.waitForTimeout(2500);
await page.screenshot({ path: `${out}/lend-won.png` });
await open('street-1');
await page.screenshot({ path: `${out}/lend-usual-rule.png` });
await page.context().close();
page = await newPage();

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
