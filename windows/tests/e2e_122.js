// 1.2.2: Großansicht – Wischen per Maus-Ziehen, Touchpad (horizontales Scrollen) und Touch. Aufruf: xvfb-run -a node tests/e2e_122.js
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow(); const errors = []; win.on('pageerror', (e) => errors.push(String(e)));
  await win.setViewportSize({ width: 1280, height: 800 }); await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', welcomed: true, langChosen: true, onboarded: true }));
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  await win.evaluate(async () => { await openLib(A.DEMO_ID); showView('feed'); const l = S.index.items.filter((m) => m.t === 'p'); openLb(l, l[0], false); });
  await win.waitForTimeout(600);
  const i = () => win.evaluate(() => lb.i);
  const r = []; r.push(await i());
  await win.mouse.move(800, 400); await win.mouse.down(); await win.mouse.move(500, 410, { steps: 8 }); await win.mouse.up(); await win.waitForTimeout(300); r.push(await i());
  await win.mouse.move(640, 400); for (let k = 0; k < 6; k++) { await win.mouse.wheel(30, 0); await win.waitForTimeout(16); } await win.waitForTimeout(500); r.push(await i());
  await win.mouse.move(500, 400); await win.mouse.down(); await win.mouse.move(800, 395, { steps: 8 }); await win.mouse.up(); await win.waitForTimeout(300); r.push(await i());
  await win.mouse.wheel(0, 300); await win.waitForTimeout(300); r.push(await i()); // senkrecht: kein Wechsel
  console.log('Index nach Ziehen links / Touchpad / Ziehen rechts / senkrecht:', r.join(' → '));
  if (r.join(',') !== '0,1,2,1,1') errors.push('Erwartet 0,1,2,1,1');
  console.log(errors.length ? 'FEHLER: ' + errors.join('; ') : 'Keine Fehler');
  await app.close(); fs.rmSync(data, { recursive: true, force: true }); process.exit(errors.length ? 1 : 0);
})();
