// Klick-Durchlauf 1.6.0: Papierkorb (Löschen aus Auswahl und Großansicht, Entf Taste, Wiederherstellen, Leeren).
// Aufruf: xvfb-run -a node tests/e2e_160.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, 'screenshots_160'); fs.mkdirSync(OUT, { recursive: true });
const errors = []; const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };
(async () => {
  const LIB = fs.mkdtempSync(path.join(os.tmpdir(), 'sclib-')); fs.cpSync(path.join(__dirname, 'fixture'), LIB, { recursive: true });
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [ROOT, '--no-sandbox', '--lang=de-DE'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | ')));
  win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|status of 403|ERR_FILE_NOT_FOUND|net::ERR|flondy\.github\.io|Content Security/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(700); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true, privHintSeen: true, tipsOn: false }));
  await win.evaluate((root) => window.scNative.addLib(root, 'Meine Fotos'), LIB);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.waitForTimeout(3000); await win.evaluate(() => document.querySelectorAll('.modal,.sharehint,.tipbubble').forEach((m) => m.remove()));
  const total = await win.evaluate(() => S.index.items.length); console.log('Dateien:', total);
  check(total >= 5, 'Bibliothek eingelesen');
  // --- aus der Auswahl löschen ---
  const picked = await win.evaluate(() => { const l = S.list.slice(0, 3); l.forEach((m) => S.sel.add(m.id)); S.selecting = true; syncSelUi(); return l.map((m) => m.rel); });
  await win.waitForTimeout(300);
  check(await win.evaluate(() => !!document.querySelector('#selbar [data-act=seltrash]')), 'Auswahlleiste: Löschen');
  await shot('01_auswahl_loeschen');
  await win.click('#selbar [data-act=seltrash]'); await win.waitForTimeout(600);
  check(await win.evaluate((n) => S.index.items.length === n - 3 && SCTrash.count() === 3, total), '3 Dateien aus allen Ansichten, im Papierkorb');
  check(picked.every((r) => fs.existsSync(path.join(LIB, ...r.split('/')))), 'Dateien liegen bis zum Leeren noch im Ordner');
  check(await win.evaluate(() => /Papierkorb/.test(document.querySelector('#nav [data-act=trash]').innerText) && /3/.test(document.querySelector('#nav [data-act=trash]').innerText)), 'Seitenleiste: Papierkorb mit Zähler');
  // --- Großansicht + Entf ---
  await win.evaluate(() => openLb(S.list, S.list[0])); await win.waitForTimeout(700);
  check(await win.evaluate(() => !!document.querySelector('#lbtop [data-act=lbtrash]')), 'Großansicht: 🗑');
  await win.keyboard.press('Delete'); await win.waitForTimeout(600);
  check(await win.evaluate(() => SCTrash.count() === 4), 'Entf Taste löscht in der Großansicht');
  await win.evaluate(() => closeLb());
  // --- Papierkorb ---
  await win.evaluate(() => ACT.trash()); await win.waitForTimeout(700);
  check(await win.evaluate(() => document.querySelectorAll('#trashbox .pv-tile').length === 4), 'Papierkorb zeigt 4 Dateien');
  await shot('02_papierkorb');
  await win.evaluate(() => ACT.trashitem(document.querySelector('#trashbox .pv-tile'), { ctrlKey: true })); await win.waitForTimeout(300);
  check(await win.evaluate(() => !!document.querySelector('#trsel')), 'Auswahl im Papierkorb');
  await win.click('#trsel [data-act=trashselrestore]'); await win.waitForTimeout(600);
  check(await win.evaluate((n) => SCTrash.count() === 3 && S.index.items.length === n - 3, total), 'Eine Datei wiederhergestellt');
  // --- Leeren ---
  await win.click('#trashbox [data-act=trashempty]'); await win.waitForTimeout(400);
  check(await win.evaluate(() => !!document.querySelector('.modal #trgo')), 'Sicherheitsabfrage vor dem Leeren');
  await shot('03_leeren_abfrage');
  const gone = await win.evaluate(() => SCTrash.list().map((m) => m.rel));
  await win.click('.modal #trgo'); await win.waitForTimeout(2500);
  const toastTxt = await win.evaluate(() => (document.querySelector('.toast') || {}).innerText || '');
  console.log('Meldung:', toastTxt);
  const removed = gone.filter((r) => !fs.existsSync(path.join(LIB, ...r.split('/')))).length;
  check(removed === 3 || /konnten nicht/.test(toastTxt), 'Leeren: Dateien in den Papierkorb des Systems (' + removed + '/3) oder ehrlich gemeldet');
  if (removed === 3) check(await win.evaluate(() => SCTrash.count() === 0 && !!document.querySelector('#trempty')), 'Papierkorb danach leer');
  await shot('04_papierkorb_leer');
  // --- nach Neustart noch gemerkt ---
  await win.evaluate(() => ACT.trashclose()); await win.evaluate(() => SCTrash.move(S.list.slice(0, 1))); await win.waitForTimeout(400);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(4000);
  check(await win.evaluate(() => SCTrash.count() === 1), 'Papierkorb bleibt nach Neustart erhalten');
  await app.close();
  console.log(errors.length ? '\nFEHLER:\n' + errors.join('\n') : '\nAlles ✓'); process.exit(errors.length ? 1 : 0);
})();
