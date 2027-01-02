// Klick-Durchlauf 1.5.0: Teilen-Quest, fertige Werbung, Funktions-Karte, Teilen-Hinweis, Danke-Geschenke,
// Was kann Snap Chronik?, interaktive Tipps, An diesem Tag, Speicherplatz. Aufruf: xvfb-run -a node tests/e2e_150.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_150'); fs.mkdirSync(OUT, { recursive: true });
const errors = []; const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };
function makeLib() {
  const lib = fs.mkdtempSync(path.join(os.tmpdir(), 'sclib-'));
  fs.cpSync(path.join(__dirname, 'fixture'), lib, { recursive: true });
  // zwei Bilder „An diesem Tag“ (heute vor 2 und 3 Jahren)
  const jpg = (function find(d) { for (const n of fs.readdirSync(d)) { const p = path.join(d, n); if (fs.statSync(p).isDirectory()) { const r = find(p); if (r) return r; } else if (/\.jpe?g$/i.test(n)) return p; } return null; })(lib);
  const now = new Date(), z = (n) => String(n).padStart(2, '0'); fs.mkdirSync(path.join(lib, 'Heute'), { recursive: true });
  for (const back of [2, 3]) { const f = path.join(lib, 'Heute', `IMG_${now.getFullYear() - back}${z(now.getMonth() + 1)}${z(now.getDate())}_120000.jpg`); require('child_process').execFileSync('ffmpeg', ['-v', 'error', '-f', 'lavfi', '-i', `color=c=0x${back === 2 ? 'ff8800' : '3388ff'}:s=800x600`, '-frames:v', '1', f]); const t = new Date(now.getFullYear() - back, now.getMonth(), now.getDate(), 12); fs.utimesSync(f, t, t); }
  return lib;
}
(async () => {
  const LIB = makeLib(); const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [ROOT, '--no-sandbox', '--lang=de-DE'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | ')));
  win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|status of 403|ERR_FILE_NOT_FOUND|net::ERR|flondy\.github\.io|Content Security/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(700); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true, privHintSeen: true }));
  await win.evaluate((root) => window.scNative.addLib(root, 'Meine Fotos'), LIB);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.waitForTimeout(3000); await win.evaluate(() => document.querySelectorAll('.modal,.sharehint,.tipbubble').forEach((m) => m.remove()));
  const otd = await win.evaluate(() => S.index.items.filter((m) => m.rel.startsWith('Heute')).map((m) => m.d)); console.log('Heute-Dateien:', otd.join(', '));

  // --- An diesem Tag + Navigation ---
  check(await win.evaluate(() => !!document.querySelector('#feed .otd')), 'Karte „An diesem Tag“ oben im Feed');
  check(await win.evaluate(() => !!document.querySelector('#navquest')), 'Leiste: Teilen & Belohnungen');
  await shot('01_an_diesem_tag');
  // --- interaktiver Tipp ---
  await win.evaluate(() => showView('cal')); await win.waitForTimeout(1300);
  check(await win.evaluate(() => !!document.querySelector('.tipbubble')), 'Tipp erscheint beim ersten Besuch (Kalender)');
  await shot('02_tipp_kalender');
  await win.click('.tipbubble [data-t=ok]'); await win.waitForTimeout(400);
  check(await win.evaluate(() => S.settings.guideSeen.includes('tip_cal') && S.settings.guideSeen.includes('used_cal')), 'Tipp gemerkt, Bereich als ausprobiert');
  await win.evaluate(() => showView('feed')); await win.evaluate(() => showView('cal')); await win.waitForTimeout(1300);
  check(await win.evaluate(() => !document.querySelector('.tipbubble')), 'Tipp kommt nur einmal');
  // --- Was kann Snap Chronik? ---
  await win.evaluate(() => ACT.guide()); await win.waitForTimeout(500);
  check(await win.evaluate(() => document.querySelectorAll('.guidemodal .gi').length === 16), 'Funktionen-Seite mit 16 Einträgen');
  await shot('03_was_kann_snap_chronik');
  await win.click('.guidemodal [data-go=map]'); await win.waitForTimeout(800);
  check(await win.evaluate(() => S.view === 'map' && !document.querySelector('.guidemodal')), 'Ausprobieren springt zur Karte');
  // --- Speicherplatz ---
  await win.evaluate(() => { document.querySelectorAll('.tipbubble').forEach((x) => x.remove()); ACT.storage(); }); await win.waitForTimeout(800);
  check(await win.evaluate(() => document.querySelectorAll('.storagemodal .stt').length > 0 && /[MK]B/.test(document.querySelector('.storagemodal .stgrid').innerText)), 'Speicherplatz: Summen und größte Dateien');
  await shot('04_speicherplatz');
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  // --- Teilen-Ansicht ---
  await win.evaluate(() => SCShare.openShare()); await win.waitForTimeout(1200);
  check(await win.evaluate(() => !!document.querySelector('.sharebox .shrank') && document.querySelectorAll('.sharebox .shtabs .chip').length === 3), 'Teilen: Rang-Leiste und 3 Reiter');
  check(await win.evaluate(() => /#Werbung/.test(document.querySelector('#sh_txt').value) && document.querySelectorAll('#sh_feat .chip.on').length === 3), 'Text mit Top 3 Funktionen und #Werbung');
  await win.click('.sharebox [data-g=card] [data-v=feature]'); await win.waitForTimeout(1500);
  check(await win.evaluate(() => !document.querySelector('#sh_featcard').hidden && document.querySelectorAll('#sh_styles .chip').length === 4), 'Funktions-Karte mit Karten-Stilen');
  await shot('05_teilen_funktion');
  await win.click('.sharebox [data-g=tab] [data-v=ads]'); await win.waitForTimeout(4000);
  check(await win.evaluate(() => document.querySelectorAll('.sharebox .adt').length > 0), 'Fertige Werbung: Raster (' + await win.evaluate(() => document.querySelectorAll('.sharebox .adt').length) + ')');
  await shot('06_fertige_werbung');
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  // --- Teilen-Quest ---
  check(await win.evaluate(() => !premium()), 'vorher kein Premium');
  await win.evaluate(() => SCQuestUI.act('share', 'wa', ['ms'])); await win.waitForTimeout(1500);
  const q = await win.evaluate(() => SCQuest.norm(S.settings.quest));
  check(q.xp === 20 && q.ach.includes('first_share') && q.ach.includes('pc_shared') && q.trialUntil > Date.now(), 'XP, Erfolge und 24 h Testzeit');
  check(await win.evaluate(() => premium()), 'Testzeit schaltet Premium frei');
  await win.evaluate(() => ACT.quest()); await win.waitForTimeout(600);
  check(await win.evaluate(() => /Premium ist aktiv/.test(document.querySelector('.questbox').innerText) && document.querySelectorAll('.questbox .qa.on').length === 2), 'Belohnungen-Seite: Countdown und 2 Erfolge');
  await shot('07_belohnungen');
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  // --- Erfolgsmoment ---
  await win.evaluate(() => ACT.simsuccess()); await win.waitForTimeout(800);
  check(await win.evaluate(() => !!document.querySelector('.sharehint')), 'Erfolgsmoment simulieren: Teilen-Hinweis');
  await shot('08_teilen_hinweis');
  await win.click('.sharehint [data-h=x]'); await win.waitForTimeout(300);
  check(await win.evaluate(() => SCQuest.norm(S.settings.quest).hintDismiss === 1), 'Wegklicken gezählt');
  // --- Danke-Geschenke ohne Store: PayPal und Patreon ---
  await win.evaluate(() => ACT.support()); await win.waitForTimeout(600);
  check(await win.evaluate(() => /Patreon/.test(document.querySelector('.modal').innerText)), 'Ohne Store: PayPal und Patreon');
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  // --- Einstellungen ---
  await win.evaluate(() => showView('settings')); await win.waitForTimeout(800);
  check(await win.evaluate(() => !!document.querySelector('[data-k=tipsOn]') && !!document.querySelector('[data-k=shareHints]') && !!document.querySelector('[data-k=adTag]')), 'Einstellungen: Tipps, Teilen-Hinweis, #Werbung');
  await shot('09_einstellungen');
  await app.close();
  console.log(errors.length ? '\nFEHLER:\n' + errors.join('\n') : '\nOK – keine Fehler');
  process.exit(errors.length ? 1 : 0);
})();
