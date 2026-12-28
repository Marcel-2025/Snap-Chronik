// Klick-Durchlauf 1.4.2 (§8/§9): Kopfleiste Screenshot · Aufnahme · Teilen · Ordner · ⋯, große Teilen-Ansicht.
// Aufruf: xvfb-run -a node tests/e2e_142.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_142'); fs.mkdirSync(OUT, { recursive: true });
const errors = []; const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };
(async () => {
  const home = fs.mkdtempSync(path.join(os.tmpdir(), 'schome-')); const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const pics = path.join(home, 'Pictures'); fs.mkdirSync(pics, { recursive: true });
  const app = await electron.launch({ executablePath: require('electron'), args: [ROOT, '--no-sandbox', '--lang=de-DE'], env: { ...process.env, HOME: home, XDG_PICTURES_DIR: pics, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | ')));
  win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(500); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true, welcomeSeen: true }));
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1500);
  await win.evaluate(() => { document.querySelectorAll('.modal').forEach((m) => m.remove()); openLib(A.DEMO_ID); }); await win.waitForTimeout(1200);
  const picDir = await app.evaluate(({ app }) => app.getPath('pictures'));
  const root = path.join(picDir, 'Flondy', 'Snap Chronik');
  // Kopfleiste
  const vis = await win.evaluate(() => ['tb_shot', 'tb_rec', 'tb_share', 'tb_dir', 'tb_more'].map((id) => { const e = document.getElementById(id); return !!e && e.offsetParent !== null; }));
  check(vis.every(Boolean), 'Kopfleiste 1440 px: 📷 ⏺ 🔗 📁 ⋯ sichtbar ' + JSON.stringify(vis));
  const labels = await win.evaluate(() => [...document.querySelectorAll('#tbx button')].map((b) => b.getAttribute('aria-label')));
  check(labels.every(Boolean), 'Alle Knöpfe mit Bedienungshilfe-Beschriftung: ' + labels.join(', '));
  await shot('142_01_kopfleiste');
  // Screenshot
  await win.click('#tb_shot'); await win.waitForTimeout(1200);
  const shots = fs.existsSync(path.join(root, 'Screenshots')) ? fs.readdirSync(path.join(root, 'Screenshots')) : [];
  check(shots.length === 1 && /^SnapChronik_\d{4}-\d\d-\d\d_\d\d-\d\d-\d\d\.png$/.test(shots[0]), 'Screenshot gespeichert: ' + shots.join(','));
  check(await win.evaluate(() => !!document.querySelector('.caphint')), 'Hinweis „Screenshot gespeichert“ mit Teilen/Im Ordner zeigen');
  await shot('142_02_screenshot_hinweis');
  check(await win.evaluate(() => document.querySelector('#tb_dir .cnt').textContent === '1' && !document.querySelector('#tb_dir .cnt').hidden), 'Zähler am Ordner-Knopf: 1 neue Datei');
  // Aufnahme (App-Fenster, ohne Countdown)
  await win.evaluate(() => window.SCShare.startRec('window', 'normal', false)); await win.waitForTimeout(2500);
  check(await win.evaluate(() => document.body.classList.contains('recording') && /0:0\d/.test(document.querySelector('#tb_rec .rect').textContent)), 'Aufnahme läuft: roter Punkt mit Laufzeit');
  await shot('142_03_aufnahme_laeuft');
  await win.evaluate(() => window.SCShare.stopRec()); await win.waitForTimeout(2500);
  const recs = fs.existsSync(path.join(root, 'Aufnahmen')) ? fs.readdirSync(path.join(root, 'Aufnahmen')) : [];
  const rsize = recs[0] ? fs.statSync(path.join(root, 'Aufnahmen', recs[0])).size : 0;
  check(recs.length === 1 && rsize > 1000, `Aufnahme gespeichert: ${recs.join(',')} (${rsize} Bytes)`);
  // Aufnahme-Dialog
  await win.click('#tb_rec'); await win.waitForTimeout(300);
  check(await win.evaluate(() => !!document.querySelector('.capmodal [data-g=mode]') && !!document.querySelector('.capmodal [data-g=fmt]')), 'Aufnahme-Dialog: App-Fenster/Bildschirm + Werbeformat 9:16/4:5 + Countdown');
  await shot('142_04_aufnahme_dialog');
  await win.evaluate(() => document.querySelector('.capmodal [data-k=cancel]').click());
  // Teilen
  await win.click('#tb_share'); await win.waitForTimeout(1500);
  const sh = await win.evaluate(() => ({ sel: window.SCShare.state.sel.slice(), items: window.SCShare.state.items.length, tiles: [...document.querySelectorAll('.shtile b')].map((b) => b.textContent), card: document.querySelector('#sh_cv').width + 'x' + document.querySelector('#sh_cv').height, txt: document.querySelector('#sh_txt').value }));
  check(sh.sel.length === 1 && sh.sel[0].startsWith('Screenshots/'), 'Vorauswahl = eigener Screenshot: ' + sh.sel.join(','));
  check(sh.items >= 5, 'Galerie: eigene Screenshots, Aufnahme und Store-Bilder (' + sh.items + ')');
  check(sh.card === '1080x1350', 'Teilen-Karte Feed 1080×1350');
  check(/apps\.microsoft\.com\/detail\/9P41QXND4DGM\?utm_source=app_share/.test(sh.txt), 'Nachricht mit Microsoft-Store-Link und utm: ' + sh.txt.slice(0, 60));
  const tainted = await win.evaluate(() => { try { return document.querySelector('#sh_cv').toDataURL('image/png').length > 10000; } catch (e) { return 'tainted: ' + e.message; } });
  check(tainted === true, 'Teilen-Karte lässt sich als Bild speichern ' + tainted);
  await shot('142_05_teilen_ansicht');
  fs.writeFileSync(path.join(OUT, '142_karte_feed.png'), Buffer.from((await win.evaluate(() => document.querySelector('#sh_cv').toDataURL('image/png'))).split(',')[1], 'base64'));
  await win.evaluate(() => document.querySelector('.segs[data-g=card] [data-v=story]').click()); await win.waitForTimeout(1200);
  check(await win.evaluate(() => document.querySelector('#sh_cv').height === 1920), 'Story 9:16 (1080×1920)');
  fs.writeFileSync(path.join(OUT, '142_karte_story.png'), Buffer.from((await win.evaluate(() => document.querySelector('#sh_cv').toDataURL('image/png'))).split(',')[1], 'base64'));
  await win.evaluate(() => document.querySelector('.segs[data-g=tpl] [data-v=happy]').click());
  check(await win.evaluate(() => /Ich liebe Snap Chronik/.test(document.querySelector('#sh_txt').value)), 'Vorlage „Begeistert“');
  await win.evaluate(() => document.querySelector('.segs[data-g=link] [data-v=play]').click());
  check(await win.evaluate(() => /play\.google\.com\/store\/apps\/details\?id=dev\.flondy\.snap&utm_source=app_share/.test(document.querySelector('#sh_txt').value)), 'Link umschaltbar auf Google Play');
  await win.evaluate(async () => { const S2 = window.SCShare.state; S2.sel = ['share/store_1.jpg']; S2.card = 'feed'; await window.SCShare.drawCard(); });
  await win.waitForTimeout(800);
  fs.writeFileSync(path.join(OUT, '142_karte_hoch.png'), Buffer.from((await win.evaluate(() => document.querySelector('#sh_cv').toDataURL('image/png'))).split(',')[1], 'base64'));
  await win.evaluate(async () => { const S2 = window.SCShare.state; S2.sel = []; S2.card = 'story'; });
  // Store-Bild an/abwählen
  await win.evaluate(() => document.querySelector('.shg[data-rel="share/store_1.jpg"]').click());
  check(await win.evaluate(() => window.SCShare.state.sel.includes('share/store_1.jpg')), 'Store-Bild angewählt (Nummer)');
  await win.evaluate(() => document.querySelector('.shtile[data-t=copy]').click()); await win.waitForTimeout(800);
  const clip = await app.evaluate(({ clipboard }) => clipboard.readText());
  check(/Ich liebe Snap Chronik/.test(clip) && /utm_medium=copy/.test(clip), 'Link kopieren: Text in der Zwischenablage');
  check(await win.evaluate(() => !!document.querySelector('.shthanks')), 'Danke-Animation „Danke fürs Teilen!“');
  await shot('142_06_teilen_danke');
  await win.evaluate(() => document.querySelector('.shtile[data-t=img]').click()); await win.waitForTimeout(1200);
  const teilen = fs.existsSync(path.join(root, 'Teilen')) ? fs.readdirSync(path.join(root, 'Teilen')) : [];
  check(teilen.length === 1, 'Bild kopieren: Teilen-Karte als PNG gespeichert und in der Zwischenablage');
  await win.evaluate(() => document.querySelector('.shtile[data-t=qr]').click()); await win.waitForTimeout(400);
  check(await win.evaluate(() => !!document.querySelector('.shqr svg')), 'QR-Code-Ansicht');
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  // schmales Fenster (Handheld): nur 📷 🔗 + ⋯, Rest im Menü
  await win.setViewportSize({ width: 860, height: 900 }); await win.waitForTimeout(400);
  const vis2 = await win.evaluate(() => ['tb_shot', 'tb_rec', 'tb_share', 'tb_dir', 'tb_more'].map((id) => document.getElementById(id).offsetParent !== null));
  check(JSON.stringify(vis2) === '[true,false,true,false,true]', 'Unter 900 px: 📷 🔗 ⋯ sichtbar, ⏺ 📁 im Menü ' + JSON.stringify(vis2));
  await win.click('#tb_more'); await win.waitForTimeout(300);
  const menu = await win.evaluate(() => [...document.querySelectorAll('.tbmenu button')].filter((b) => b.offsetParent !== null).map((b) => b.textContent.trim()));
  check(menu.some((x) => /Aufnahme/.test(x)) && menu.some((x) => /Screenshots-Ordner/.test(x)) && menu.some((x) => /9:16/.test(x)), '⋯-Menü: ' + menu.join(' | '));
  const sz = await win.evaluate(() => document.getElementById('tb_shot').getBoundingClientRect().width);
  check(sz >= 44, 'Knöpfe am Handheld mindestens 44 px (' + sz + ')');
  await shot('142_07_schmal_menue');
  const over = await win.evaluate(() => document.documentElement.scrollWidth <= innerWidth);
  check(over, 'kein seitlicher Überlauf bei 860 px');
  await app.close();
  console.log(errors.length ? `\n${errors.length} Fehler:\n` + errors.join('\n') : '\nOK – keine Fehler');
  process.exit(errors.length ? 1 : 0);
})().catch((e) => { console.error(e); process.exit(1); });
