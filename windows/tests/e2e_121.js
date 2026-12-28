// Klick-Durchlauf 1.2.1 (ganze Bilder, Favoriten). Aufruf: xvfb-run -a node tests/e2e_121.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const OUT = process.argv[2] || path.join(__dirname, '..', 'screenshots_121'); fs.mkdirSync(OUT, { recursive: true });
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, SC_STORE_TEST: '1', TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  const errors = []; win.on('pageerror', (e) => errors.push(String(e))); win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(1000); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', welcomed: true, langChosen: true, onboarded: true }));
  // Echte Bibliothek mit verschiedenen Formaten (hoch, quer, Panorama, quadratisch, per EXIF gedreht)
  await win.evaluate((root) => window.scNative.addLib(root, 'Formate'), path.join(__dirname, 'fixture_formate'));
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  await win.evaluate(async () => { const l = (await A.libs())[0]; await openLib(l.id); showView('feed'); });
  await win.waitForTimeout(6000); // Vorschaubilder entstehen im Hintergrund
  await shot('60_ganze_bilder_formate');
  const tiles = await win.evaluate(() => [...document.querySelectorAll('#feed .tile')].map((t) => { const r = t.getBoundingClientRect(); const im = t.querySelector('img.th'); return { rel: byId.get(t.dataset.i).rel.split('/').pop(), tile: +(r.width / r.height).toFixed(3), img: im && im.naturalWidth ? +(im.naturalWidth / im.naturalHeight).toFixed(3) : null }; }));
  console.log('Kacheln:', JSON.stringify(tiles));
  const bad = tiles.filter((t) => !t.img || Math.abs(t.tile - t.img) > 0.04 * t.img);
  if (bad.length) errors.push('Kachel ≠ Bildformat: ' + JSON.stringify(bad));
  const rot = tiles.find((t) => /gedreht/.test(t.rel)); if (!rot || rot.img > 1) errors.push('Gedrehtes Foto nicht hochkant: ' + JSON.stringify(rot));
  const ratios = await win.evaluate(async () => A.ratios(S.lib)); console.log('Gespeicherte Seitenverhältnisse:', Object.keys(ratios).length);
  if (Object.keys(ratios).length < 7) errors.push('ratios.json unvollständig');
  // Kacheln füllen (alter Modus) zum Vergleich
  await win.evaluate(async () => { await setSetting({ fillTiles: true }); applyLook(); }); await shot('61_kacheln_fuellen_vergleich');
  await win.evaluate(async () => { await setSetting({ fillTiles: false }); applyLook(); });
  // Demo: Feed und Favoriten
  await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(1500);
  await win.evaluate(() => showView('feed')); await shot('62_demo_ganze_bilder');
  await win.click('[data-act=view][data-v=favs]'); await shot('63_favoriten_leer');
  await win.evaluate(async () => { const it = S.index.items.filter((m, i) => i % 9 === 0).slice(0, 14); for (const m of it) { m.fav = true; S.favs.add(m.id); } await A.setFavs(S.lib, [...S.favs]); renderFavs(); });
  await shot('64_favoriten');
  await win.click('[data-act=favshow]'); await win.waitForTimeout(800); await shot('65_favoriten_diashow');
  const lbn = await win.evaluate(() => lb.list.length); console.log('Diashow-Liste:', lbn); if (lbn !== 14) errors.push('Diashow sollte 14 Favoriten zeigen');
  await win.keyboard.press('f'); await win.waitForTimeout(300); await win.keyboard.press('Escape'); await win.waitForTimeout(600);
  const after = await win.evaluate(() => document.querySelectorAll('#favlist .tile').length); console.log('Favoriten nach Entfernen:', after); if (after !== 13) errors.push('Entfernen aus Favoriten nicht übernommen');
  await win.setViewportSize({ width: 820, height: 1180 }); await win.evaluate(() => showView('feed')); await shot('66_tablet_hoch_ganze_bilder');
  await win.evaluate(() => showView('favs')); await shot('67_tablet_hoch_favoriten');
  await win.setViewportSize({ width: 430, height: 900 }); await win.evaluate(() => showView('feed')); await shot('68_schmal_ganze_bilder');
  console.log(errors.length ? 'FEHLER:\n' + errors.join('\n') : 'Keine Fehler');
  await app.close(); fs.rmSync(data, { recursive: true, force: true });
  process.exit(errors.length ? 1 : 0);
})();
