// Klick-Durchlauf 1.4.1: Ordner-Baum + Ordner ausblenden, ganze Tage auswählen, Ordner wechseln/entfernen,
// Pro-Test-Schalter nur im Test-Build. Aufruf: xvfb-run -a node tests/e2e_141.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_141'); fs.mkdirSync(OUT, { recursive: true });
const errors = []; const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };

function makeLib() {
  const lib = fs.mkdtempSync(path.join(os.tmpdir(), 'sclib-'));
  fs.cpSync(path.join(__dirname, 'fixture'), lib, { recursive: true });
  const src = path.join(__dirname, 'fixture', 'Google Fotos', 'Kamera'); const img = fs.readdirSync(src).find((f) => /\.(jpe?g|png)$/i.test(f));
  const shots = path.join(lib, 'Bilder', 'Bildschirmfotos'); fs.mkdirSync(path.join(shots, 'Alt'), { recursive: true });
  for (let i = 1; i <= 3; i++) fs.copyFileSync(path.join(src, img), path.join(shots, `Screenshot_20230${i}05-120000.jpg`));
  fs.copyFileSync(path.join(src, img), path.join(shots, 'Alt', 'Screenshot_20220105-120000.jpg'));
  fs.cpSync(path.join(__dirname, 'fixture_exif'), path.join(lib, 'Kamera EXIF'), { recursive: true });
  return lib;
}
function makeTestApp() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'scapp-'));
  for (const f of ['main.js', 'preload.js']) fs.copyFileSync(path.join(ROOT, f), path.join(dir, f));
  for (const d of ['src', 'renderer']) fs.cpSync(path.join(ROOT, d), path.join(dir, d), { recursive: true });
  const pkg = JSON.parse(fs.readFileSync(path.join(ROOT, 'package.json'), 'utf8')); pkg.scTestBuild = true; pkg.productName = 'Snap Chronik TEST';
  fs.writeFileSync(path.join(dir, 'package.json'), JSON.stringify(pkg, null, 2));
  fs.symlinkSync(path.join(ROOT, 'node_modules'), path.join(dir, 'node_modules'));
  return dir;
}
async function launch(appDir, data) {
  const app = await electron.launch({ executablePath: require('electron'), args: [appDir, '--no-sandbox', '--lang=de-DE'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | ')));
  win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  return { app, win };
}
(async () => {
  const LIB = makeLib(); const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  let { app, win } = await launch(ROOT, data);
  const shot = async (n) => { await win.waitForTimeout(600); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true }));
  await win.evaluate((root) => window.scNative.addLib(root, 'Meine Fotos'), LIB);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.waitForTimeout(2000);
  const n0 = await win.evaluate(() => S.list.length);
  const nShots = await win.evaluate(() => S.list.filter((m) => m.rel.startsWith('Bilder/Bildschirmfotos/')).length);
  check(nShots === 4, `Bildschirmfotos im Feed vor dem Ausblenden: ${nShots}`);
  // Sofort-Vorschau aus EXIF (mit Drehung) und größere Scrollleiste
  const q = await win.evaluate(async () => {
    const out = {}; for (const n of ['quer_normal', 'hoch_gedreht', 'hoch_mit_raendern']) {
      const m = S.index._all.find((x) => x.rel === 'Kamera EXIF/' + n + '.jpg'); const u = A.quick(S.lib, m);
      out[n] = await new Promise((r) => { const im = new Image(); im.onload = () => r([im.naturalWidth, im.naturalHeight]); im.onerror = () => r(null); im.src = u; });
    } return out; });
  check(JSON.stringify(q.quer_normal) === '[160,120]' && JSON.stringify(q.hoch_gedreht) === '[120,160]' && q.hoch_mit_raendern === null, 'Sofort-Vorschau aus EXIF, richtig gedreht, mit Rändern abgelehnt: ' + JSON.stringify(q));
  const sbw = await win.evaluate(() => { const f = document.querySelector('#v-feed'); return f.offsetWidth - f.clientWidth; });
  check(sbw >= 20, 'Scrollleiste im Feed ' + sbw + ' px breit');
  // Release-Start: kein Test-Schalter
  await win.evaluate(() => showView('settings')); await win.waitForTimeout(300);
  check(await win.evaluate(() => !document.querySelector('[data-act=devpro]') && !document.querySelector('.badge.testb')), 'Normaler Build: kein Pro-Test-Schalter, kein TEST-Abzeichen');
  // Ordner-Baum
  await win.evaluate(() => showView('feed'));
  await win.click('#chips [data-act=ftree]'); await win.waitForTimeout(300);
  check(await win.evaluate(() => document.body.classList.contains('ftree-on') && !!document.querySelector('#ftree .ftrow')), 'Ordner-Baum öffnet neben dem Feed');
  await win.click('#ftree .ftrow[data-p="Bilder"] .ftx'); await win.waitForTimeout(200);
  check(await win.evaluate(() => !!document.querySelector('#ftree .ftrow[data-p="Bilder/Bildschirmfotos"]')), 'Aufklappen zeigt Unterordner');
  await shot('141_01_ordnerbaum');
  await win.click('#ftree .ftrow[data-p="Bilder/Bildschirmfotos"] .ftn'); await win.waitForTimeout(400);
  check(await win.evaluate(() => S.list.length === 4 && S.list.every((m) => m.rel.startsWith('Bilder/Bildschirmfotos/'))), 'Ordner anklicken zeigt nur dessen Bilder (inkl. Unterordner)');
  await shot('141_02_ordner_gewaehlt');
  await win.click('#ftree .ftrow[data-p=""]'); await win.waitForTimeout(300);
  check(await win.evaluate((n) => S.list.length === n, n0), '„Alle Ordner“ zeigt wieder alles');
  // Ausblenden
  await win.click('#ftree .ftrow[data-p="Bilder/Bildschirmfotos"] [data-act=fthide]'); await win.waitForTimeout(500);
  const after = await win.evaluate(() => [S.list.length, S.list.some((m) => m.rel.startsWith('Bilder/Bildschirmfotos/')), S.index.items.length, S.index._all.length]);
  check(after[0] === n0 - 4 && !after[1], `Ausgeblendet: Feed ${n0} → ${after[0]}`);
  check(after[2] === after[3] - 4, 'Ausgeblendete Bilder fehlen auch in Kalender/Chronik/Karte (Index sichtbar ' + after[2] + ' von ' + after[3] + ')');
  check(await win.evaluate(() => !!document.querySelector('#ftree .ftrow.hid[data-p="Bilder/Bildschirmfotos"]')), 'Ordner im Baum als ausgeblendet markiert');
  await shot('141_03_ausgeblendet');
  const saved = await win.evaluate(() => window.scNative.settingsGet());
  check(JSON.stringify(Object.values(saved.hiddenFolders || {})) === '[["Bilder/Bildschirmfotos"]]', 'Ausblenden gespeichert: ' + JSON.stringify(saved.hiddenFolders));
  // Bleibt nach Neustart
  await win.evaluate(() => location.reload()); await win.waitForTimeout(2500);
  check(await win.evaluate(() => !S.list.some((m) => m.rel.startsWith('Bilder/Bildschirmfotos/'))), 'Bleibt nach Neustart ausgeblendet');
  // Wieder einblenden über Info in der Großansicht (umgekehrt: Ordner aus Info ausblenden)
  await win.evaluate(() => { S.ftree = true; buildChrome(); renderFtree(); });
  await win.click('#ftree [data-act=ftshowall]'); await win.waitForTimeout(400);
  check(await win.evaluate((n) => S.list.length === n, n0), 'Ausgeblendete Ordner wieder einblenden');
  await win.evaluate(() => { const m = S.list.find((x) => x.rel.startsWith('Bilder/Bildschirmfotos/Alt/')); openLb(S.list, m); document.querySelector('#lb').classList.add('info'); renderAside(m); });
  await win.waitForTimeout(300);
  check(await win.evaluate(() => !!document.querySelector('#lbaside [data-act=hidefolder][data-p="Bilder/Bildschirmfotos/Alt"]')), 'Info zeigt „Diesen Ordner in Fotos ausblenden“');
  await shot('141_04_info_ausblenden');
  await win.click('#lbaside [data-act=hidefolder]'); await win.waitForTimeout(400);
  check(await win.evaluate((n) => S.list.length === n - 1 && !document.querySelector('#lb').classList.contains('on'), n0), 'Aus Info ausgeblendet (1 Bild weniger, Großansicht geschlossen)');
  await win.evaluate(() => { S.hidden = []; saveHidden(); S.ftree = false; buildChrome(); renderFtree(); });
  // Ganze Tage auswählen
  const day = await win.evaluate(() => S.days.find(([, ms]) => ms.length >= 2)[0]);
  await win.hover(`#feed .day[data-day="${day}"] h3`); await win.waitForTimeout(200);
  check(await win.isVisible(`#feed .day[data-day="${day}"] .daysel`), '„Tag auswählen“ erscheint am Tag');
  await win.click(`#feed .day[data-day="${day}"] .daysel`); await win.waitForTimeout(300);
  const sel = await win.evaluate((d) => [S.sel.size, S.list.filter((m) => m.day === d).length, document.querySelector(`#feed .day[data-day="${d}"] .daysel`).textContent], day);
  check(sel[0] === sel[1] && sel[0] >= 2 && sel[2] === 'Tag abwählen', `Ganzer Tag ausgewählt (${sel[0]}), Knopf „${sel[2]}“`);
  await shot('141_05_tag_ausgewaehlt');
  await win.click(`#feed .day[data-day="${day}"] .daysel`); await win.waitForTimeout(200);
  check(await win.evaluate(() => S.sel.size === 0 && !S.selecting), 'Tag wieder abgewählt');
  // Album aus Ordnern öffnet den Feed
  await win.evaluate(() => showView('albums')); await win.waitForTimeout(500);
  if (await win.evaluate(() => !!document.querySelector('.albums:not(.ualbums) .album'))) {
    await win.click('.albums:not(.ualbums) .album .cv'); await win.waitForTimeout(500);
    check(await win.evaluate(() => S.view === 'feed' && !!S.filt.album && !document.querySelector('#lb').classList.contains('on')), 'Album antippen öffnet den Feed (keine Großansicht)');
  }
  // Ordner wechseln / entfernen im Bibliotheks-Menü
  await win.evaluate(() => { S.filt.album = null; buildChrome(); applyFilter(); showView('feed'); });
  await win.click('#libbtn'); await win.waitForTimeout(300);
  check(await win.evaluate(() => !!document.querySelector('.libsel .menu [data-act=libchange]') && !!document.querySelector('.libsel .menu [data-act=libremove]')), 'Bibliotheks-Menü: Ordner wechseln + Entfernen');
  await shot('141_06_bibliothek_menue');
  await win.click('.libsel .menu [data-act=libremove]'); await win.waitForTimeout(300);
  await win.click('.modal #del'); await win.waitForTimeout(800);
  check(await win.evaluate(async () => (await window.scNative.libs()).length === 0 && !S.lib), 'Bibliothek entfernt (Fotos bleiben im Ordner)');
  check(fs.existsSync(path.join(LIB, 'Bilder', 'Bildschirmfotos', 'Alt')), 'Dateien im Ordner unberührt');
  await app.close();

  // Test-Build: Pro-Schalter
  const TAPP = makeTestApp(); const data2 = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  ({ app, win } = await launch(TAPP, data2));
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true })); await win.evaluate(() => location.reload()); await win.waitForTimeout(1500);
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(1000);
  check(await win.evaluate(() => S.info.testBuild === true && !premium() && !!document.querySelector('.badge.testb')), 'Test-Build: TEST-Abzeichen, Pro zunächst aus');
  await win.evaluate(() => showView('settings')); await win.waitForTimeout(300);
  await win.click('[data-act=devpro]'); await win.waitForTimeout(800);
  check(await win.evaluate(() => premium() && S.ent.packs.includes('retro') && S.ent.packs.includes('neon') && S.ent.packs.includes('natur')), 'Schalter schaltet Pro + alle Design-Pakete frei');
  await shot('141_07_testbuild_pro_an');
  await win.evaluate(() => location.reload()); await win.waitForTimeout(2000);
  check(await win.evaluate(() => premium()), 'Pro-Test bleibt nach Neustart an');
  await win.evaluate(() => { document.querySelectorAll('.modal').forEach((m) => m.remove()); showView('settings'); }); await win.click('[data-act=devpro]'); await win.waitForTimeout(800);
  check(await win.evaluate(() => !premium()), 'Schalter aus → wieder Gratis');
  await app.close();
  console.log(errors.length ? `\n${errors.length} Fehler:\n` + errors.join('\n') : '\nOK – keine Fehler');
  process.exit(errors.length ? 1 : 0);
})().catch((e) => { console.error(e); process.exit(1); });
