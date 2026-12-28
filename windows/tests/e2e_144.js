// Klick-Durchlauf 1.4.4: Privater Bereich nur ausblenden (Originale bleiben), gut sichtbar, PIN, Mehrfachauswahl,
// Mehr Apps von Flondy Dev. mit PC Apps. Aufruf: xvfb-run -a node tests/e2e_144.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os'); const { execFileSync } = require('child_process');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_144'); fs.mkdirSync(OUT, { recursive: true });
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

  // --- Gut sichtbar: Chip „Privat“, Seitenleiste, Kopfzeile ---
  check(await win.evaluate(() => !!document.querySelector('#chips .privchip')), 'Chip „Privat“ in Fotos');
  check(await win.evaluate(() => !!document.querySelector('#nav .moreapps-nav') && !!document.querySelector('#mahead')), 'Mehr Apps in Seitenleiste und Kopfzeile');
  const nb = await win.evaluate(() => { const r = document.querySelector('#nav .moreapps-nav').getBoundingClientRect(); return { top: r.top, h: innerHeight }; });
  check(nb.top < nb.h * 0.75, 'Mehr Apps in der Seitenleiste weit oben sichtbar (y ' + Math.round(nb.top) + ' von ' + nb.h + ')');
  check(await win.evaluate(() => !!document.querySelector('#nav #navpriv')), 'Privat als eigener Bereich in der Seitenleiste');
  check(await win.evaluate(() => !!document.querySelector('#privhint')), 'einmaliger Hinweis zum privaten Bereich');
  await shot('01_start');
  await win.click('#phok'); await win.waitForTimeout(300);
  check(await win.evaluate(() => !document.querySelector('#privhint') && S.settings.privHintSeen === true), 'Hinweis geschlossen und gemerkt');

  // --- Privater Bereich: nur ausblenden ---
  const before = await win.evaluate(() => S.index.items.length);
  const allBefore = await win.evaluate(() => S.index._all.length);
  const pick = await win.evaluate(() => S.list.filter((m) => m.t === 'p').slice(0, 2).map((m) => ({ id: m.id, rel: m.rel })));
  await win.evaluate((ids) => { for (const id of ids) S.sel.add(id); S.selecting = true; syncSelUi(); }, pick.map((p) => p.id));
  await win.click('#selbar [data-act=selprivate]'); await win.waitForTimeout(300);
  check(await win.evaluate(() => /nichts gelöscht/.test(document.querySelector('.modal').textContent)), 'Nachfrage sagt: es wird nichts gelöscht');
  await shot('02_privat_frage');
  await win.click('#pgo'); await win.waitForTimeout(1200);
  const after = await win.evaluate(() => S.index.items.length);
  check(after === before - 2, `Ansicht ohne die 2 Dateien: ${before} → ${after}`);
  check(await win.evaluate((n) => S.index._all.length === n, allBefore), 'Bibliothek selbst unverändert');
  check(await win.evaluate((ids) => !S.list.some((m) => ids.includes(m.id)), pick.map((p) => p.id)), 'Nicht mehr im Feed');
  check(pick.every((p) => fs.existsSync(path.join(LIB, ...p.rel.split('/')))), 'Originale bleiben im Ordner');
  const pdir = path.join(data, 'SnapChronik_Daten', 'privat');
  check(!fs.existsSync(pdir) || !fs.readdirSync(pdir).some((f) => f.endsWith('.scv') && f !== 'index.scv'), 'nichts kopiert oder verschlüsselt');
  // nach Abgleich und Neustart weiter ausgeblendet
  await win.evaluate(() => A.syncLib(S.lib)); await win.waitForTimeout(2000);
  check(await win.evaluate((ids) => !S.index.items.some((m) => ids.includes(m.id)), pick.map((p) => p.id)), 'auch nach dem Abgleich ausgeblendet');
  await win.evaluate(() => location.reload()); await win.waitForTimeout(3500);
  check(await win.evaluate((ids) => !S.list.some((m) => ids.includes(m.id)) && S.priv.size === 2, pick.map((p) => p.id)), 'nach Neustart weiter ausgeblendet');
  // öffnen über den Chip
  await win.click('#chips .privchip'); await win.waitForTimeout(1200);
  check(await win.evaluate(() => document.querySelectorAll('#privbox .pv-tile').length === 2), 'Privater Bereich zeigt 2 Dateien');
  const loaded = await win.evaluate(async () => { const im = document.querySelector('#privbox .pv-tile img'); if (!im.complete) await new Promise((r) => { im.onload = r; im.onerror = r; setTimeout(r, 3000); }); return im.naturalWidth; });
  check(loaded > 0, 'Vorschaubild im privaten Bereich (' + loaded + ' px)');
  await shot('03_privat');
  await win.click('#privbox .pv-tile'); await win.waitForTimeout(800);
  check(await win.evaluate(() => !!document.querySelector('#lbtop [data-act=lbrestore]') && !document.querySelector('#lbtop [data-act=lbvdel]') && !document.querySelector('#lbtop [data-act=fav]')), 'Großansicht privat: Wieder zeigen, kein Löschen, kein Favorit');
  await shot('04_privat_ansicht');
  await win.click('#lbtop [data-act=lbrestore]'); await win.waitForTimeout(1200);
  check(await win.evaluate(() => document.querySelectorAll('#privbox .pv-tile').length === 1), 'nach „Wieder in Fotos zeigen“ 1 Datei übrig');
  check(await win.evaluate((n) => S.index.items.length === n, before - 1), 'wieder im Feed');
  // PIN
  await win.click('[data-act=privpin]'); await win.fill('#p1', '2468'); await win.fill('#p2', '2468'); await win.click('#psave'); await win.waitForTimeout(600);
  await win.evaluate(() => window.SCPrivate.close()); await win.waitForTimeout(300);
  await win.evaluate(() => window.SCPrivate.open()); await win.waitForTimeout(400);
  await win.fill('#pin', '1111'); await win.click('#pinok'); await win.waitForTimeout(400);
  check(await win.evaluate(() => /stimmt nicht/.test(document.querySelector('#pinmsg').textContent) && !document.querySelector('#privbox.on')), 'falsche PIN abgewiesen');
  await win.fill('#pin', '2468'); await win.click('#pinok'); await win.waitForTimeout(1000);
  check(await win.evaluate(() => !!document.querySelector('#privbox.on')), 'richtige PIN öffnet');
  // Mehrfachauswahl: 2 weitere hinein, beide auf einmal wieder zeigen
  await win.evaluate(() => window.SCPrivate.close());
  const more = await win.evaluate(() => S.list.filter((m) => m.t === 'p').slice(0, 2).map((m) => m.id));
  await win.evaluate((ids) => { for (const id of ids) S.sel.add(id); S.selecting = true; syncSelUi(); }, more);
  await win.click('#selbar [data-act=selprivate]'); await win.waitForTimeout(300); await win.click('#pgo'); await win.waitForTimeout(1200);
  await win.evaluate(() => window.SCPrivate.open()); await win.waitForTimeout(400);
  if (await win.$('#pin')) { await win.fill('#pin', '2468'); await win.click('#pinok'); await win.waitForTimeout(1000); }
  check(await win.evaluate(() => document.querySelectorAll('#privbox .pv-tile').length === 3), 'jetzt 3 Dateien privat');
  await win.click('#privbox .pv-tile[data-i="0"]', { button: 'right' }); await win.waitForTimeout(300);
  await win.click('#privbox .pv-tile[data-i="1"]', { modifiers: ['Control'] }); await win.waitForTimeout(300);
  check(await win.evaluate(() => window.SCPrivate.state.sel.size === 2 && !!document.querySelector('#pvsel') && !document.querySelector('#pvsel [data-act=privseldel]')), 'Mehrfachauswahl ohne Löschen');
  await shot('05_privat_auswahl');
  await win.click('[data-act=privselrestore]'); await win.waitForTimeout(1200);
  check(await win.evaluate(() => document.querySelectorAll('#privbox .pv-tile').length === 1 && window.SCPrivate.state.sel.size === 0), 'zwei auf einmal wieder in Fotos');
  await win.evaluate(() => window.SCPrivate.close()); await win.waitForTimeout(300);

  // --- Mehr Apps von Flondy Dev. ---
  await win.click('#nav .moreapps-nav'); await win.waitForTimeout(900);
  check(await win.evaluate(() => document.querySelectorAll('#morebox .ma-card.pc').length === 17), 'Mehr Apps: 17 PC Apps');
  check(await win.evaluate(() => [...document.querySelectorAll('#morebox [data-act=mastore]')].every((b) => /^9[A-Z0-9]{11}$/.test(b.dataset.id))), 'Microsoft Store Kennungen gültig');
  check(await win.evaluate(() => !document.querySelector('#morebox [data-p="dev.flondy.snap"]')), 'Snap Chronik nicht doppelt');
  const icons = await win.evaluate(async () => { const ims = [...document.querySelectorAll('#morebox img')]; await Promise.all(ims.map((im) => im.complete ? 0 : new Promise((r) => { im.onload = r; im.onerror = r; }))); return ims.filter((im) => im.naturalWidth > 0).length + '/' + ims.length; });
  check(icons.split('/')[0] === icons.split('/')[1], 'alle App Symbole geladen: ' + icons);
  const opened = []; await app.evaluate(({ shell }) => { shell.openExternal = async (u) => { global.__opened = (global.__opened || []).concat(u); }; });
  await win.click('#morebox [data-act=mastore]'); await win.waitForTimeout(300);
  const urls = await app.evaluate(() => global.__opened || []);
  check(urls.length === 1 && /^ms-windows-store:\/\/pdp\/\?productid=9/.test(urls[0]), 'Microsoft Store öffnet direkt: ' + urls[0]);
  await shot('06_mehr_apps');
  await win.keyboard.press('Escape'); await win.waitForTimeout(300);
  check(await win.evaluate(() => !document.querySelector('#morebox.on')), 'Esc schließt');
  await win.evaluate(() => showView('settings')); await win.waitForTimeout(500);
  check(await win.evaluate(() => { const b = document.querySelector('#settings .ma-banner'); return !!b && b.getBoundingClientRect().top < 300; }), 'Banner oben in den Einstellungen');
  await shot('07_einstellungen');
  await win.setViewportSize({ width: 900, height: 800 }); await win.click('#mahead'); await win.waitForTimeout(600); await shot('08_mehr_apps_schmal');
  await app.close();
  console.log(errors.length ? '\nFEHLER:\n' + errors.join('\n') : '\nOK – keine Fehler');
  process.exit(errors.length ? 1 : 0);
})();
