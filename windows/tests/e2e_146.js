// Klick-Durchlauf 1.4.6: Privater Bereich nur ausblenden (Originale bleiben), gut sichtbar, PIN, Mehrfachauswahl,
// Mehr Apps von Flondy Dev. mit PC Apps. Aufruf: xvfb-run -a node tests/e2e_146.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os'); const { execFileSync } = require('child_process');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_146'); fs.mkdirSync(OUT, { recursive: true });
const errors = []; const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };

function makeLib() {
  const lib = fs.mkdtempSync(path.join(os.tmpdir(), 'sclib-'));
  fs.cpSync(path.join(__dirname, 'fixture'), lib, { recursive: true });
  // ein 40 s Video zum Spulen
  const v = path.join(lib, 'Videos', 'VID_20240301_101500.mp4'); fs.mkdirSync(path.dirname(v), { recursive: true });
  try { execFileSync('ffmpeg', ['-v', 'error', '-f', 'lavfi', '-i', 'testsrc=size=640x360:rate=25', '-t', '40', '-pix_fmt', 'yuv420p', '-c:v', 'libx264', '-movflags', '+faststart', v]); } catch { /* ohne ffmpeg nur der Rest */ }
  return lib;
}
(async () => {
  const LIB = makeLib(); const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [ROOT, '--no-sandbox', '--lang=de-DE'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | ')));
  win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|status of 403|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(600); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true }));
  await win.evaluate((root) => window.scNative.addLib(root, 'Meine Fotos'), LIB);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.waitForTimeout(2000);

  // --- 1.4.6: ganze Bilder, Format, Zeitleiste, Kompakt ---
  await win.evaluate(() => { S.settings.fillTiles = true; applyLook(); });
  check(await win.evaluate(() => !document.body.classList.contains('fill-tiles')), 'Kacheln füllen wirkt nicht mehr (immer ganzes Bild)');
  check(await win.evaluate(() => getComputedStyle(document.querySelector('#feed .tile img.th, #feed .tile')).objectFit !== 'cover'), 'Kachelbild nicht beschnitten');
  check(await win.evaluate(() => !!document.querySelector('#chips [data-act=orient][data-o=h]') && !!document.querySelector('#chips [data-act=orient][data-o=q]')), 'Chips Hochformat und Querformat');
  const all = await win.evaluate(() => S.list.length);
  await win.click('#chips [data-act=orient][data-o=q]'); await win.waitForTimeout(800);
  const q = await win.evaluate(() => ({ n: S.list.length, ok: S.list.every((m) => arOf(m) > 1.02) }));
  check(q.ok && q.n < all, 'Querformat filtert: ' + q.n + ' von ' + all);
  await shot('01_querformat');
  await win.click('#chips [data-act=orient][data-o=h]'); await win.waitForTimeout(800);
  check(await win.evaluate(() => S.list.every((m) => arOf(m) < 0.98)), 'Hochformat filtert');
  await win.click('#chips [data-act=orient][data-o=h]'); await win.waitForTimeout(600);
  check(await win.evaluate((n) => S.list.length === n, all), 'Filter wieder aus');
  check(await win.evaluate(() => document.querySelectorAll('#feed section.day').length > 1), 'Zeitleiste an: mehrere Tage');
  await win.click('#chips [data-act=sw][data-k=timeline]'); await win.waitForTimeout(900);
  check(await win.evaluate(() => S.days.length === 1 && S.days[0][0] === '*' && document.querySelectorAll('#feed section.day').length === 1), 'Zeitleiste aus: ein durchgehendes Raster');
  await win.click('#chips [data-act=sw][data-k=compact]'); await win.waitForTimeout(700);
  check(await win.evaluate(() => getComputedStyle(document.documentElement).getPropertyValue('--tile').trim() === '84px'), 'Kompakt: kleine Kacheln');
  await shot('02_kompakt_ohne_zeitleiste');
  await win.click('#chips [data-act=sw][data-k=timeline]'); await win.click('#chips [data-act=sw][data-k=compact]'); await win.waitForTimeout(700);
  check(await win.evaluate(() => S.settings.timeline !== false && !S.settings.compact), 'zurückgestellt');
  check(await win.evaluate(() => { const st = [...document.styleSheets].flatMap((s) => { try { return [...s.cssRules]; } catch { return []; } }); const r = st.find((x) => x.selectorText === '.pv-tile img, .pv-tile video'); return r && r.style.objectFit === 'contain'; }), 'Privat zeigt ganze Bilder');
  await app.close();
  console.log(errors.length ? '\nFEHLER:\n' + errors.join('\n') : '\nOK – keine Fehler');
  process.exit(errors.length ? 1 : 0);
})();
