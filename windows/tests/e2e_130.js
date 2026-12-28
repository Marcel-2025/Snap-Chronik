// Klick-Durchlauf 1.3.0 (Auswahl, eigene Alben, Sortierung, laufender Ordner-Abgleich). Aufruf: xvfb-run -a node tests/e2e_130.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const OUT = process.argv[2] || path.join(__dirname, '..', 'screenshots_130'); fs.mkdirSync(OUT, { recursive: true });
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const lib = fs.mkdtempSync(path.join(os.tmpdir(), 'sclib-')); fs.cpSync(path.join(__dirname, 'fixture_formate'), lib, { recursive: true });
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, SC_STORE_TEST: '1', TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  const errors = []; win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 4).join(' | '))); win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(900); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  for (const lang of ['de', 'en']) {
    await win.evaluate((l) => window.scNative.settingsSet({ lang: l, skin: 'sonne', welcomed: true, langChosen: true, onboarded: true, sort: 'new' }), lang);
    await win.evaluate(() => location.reload()); await win.waitForTimeout(1500);
    await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
    await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(800); await win.evaluate(() => showView('feed')); await win.waitForTimeout(1200);
    // gedrückt halten
    const tiles = await win.$$('#feed .tile');
    const b0 = await tiles[0].boundingBox(); await win.mouse.move(b0.x + 20, b0.y + 20); await win.mouse.down(); await win.waitForTimeout(700); await win.mouse.up();
    check(await win.evaluate(() => S.selecting && S.sel.size === 1), `[${lang}] Gedrückt halten startet Auswahl`);
    await tiles[1].click(); await tiles[2].click({ modifiers: ['Control'] }); await tiles[5].click({ modifiers: ['Shift'] });
    const n = await win.evaluate(() => S.sel.size); check(n === 6, `[${lang}] Klick/Strg/Umschalt wählen weitere (${n})`);
    await shot(`70_auswahl_${lang}`);
    await win.click('#selbar [data-act=selalbum]'); await win.waitForTimeout(300);
    await win.fill('.modal #an', lang === 'en' ? 'Holiday' : 'Urlaub'); await shot(`71_album_dialog_${lang}`);
    await win.click('.modal #anew'); await win.waitForTimeout(400);
    check(await win.evaluate(() => S.albums.length === 1 && S.albums[0].items.length === 6 && !S.selecting), `[${lang}] Neues Album mit 6 Elementen`);
    // Alle auswählen + Favorit
    await win.keyboard.press('Control+a'); const all = await win.evaluate(() => [S.sel.size, S.list.length]); check(all[0] === all[1], `[${lang}] Strg+A wählt alle (${all[0]})`);
    await win.click('#selbar [data-act=selfav]'); await win.waitForTimeout(300);
    check(await win.evaluate(() => S.favs.size === S.index.items.length), `[${lang}] Alle als Favorit`);
    await win.evaluate(async () => { S.favs.clear(); S.index.items.forEach((m) => (m.fav = false)); await A.setFavs(S.lib, []); applyFilter(); });
    await win.evaluate(() => showView('albums')); await shot(`72_meine_alben_${lang}`);
    await win.click('.ualbums [data-act=ualbum]'); await win.waitForTimeout(500);
    check(await win.evaluate(() => S.list.length === 6), `[${lang}] Album öffnet 6 Elemente`);
    await shot(`73_album_offen_${lang}`);
    await win.click('#feed .tile', { button: 'right' }); await win.waitForTimeout(200);
    await win.click('#selbar [data-act=selremove]'); await win.waitForTimeout(300);
    check(await win.evaluate(() => S.albums[0].items.length === 5 && S.list.length === 5), `[${lang}] Aus Album entfernen`);
    await win.click('#feed [data-act=clearalbum]');
    await win.click('[data-act=sortmenu]'); await shot(`74_sortierung_menue_${lang}`);
    await win.click('.sortmenu [data-k=size]'); await win.waitForTimeout(500);
    const sz = await win.evaluate(() => S.list.map((m) => m.size)); check(sz.every((v, i) => !i || sz[i - 1] >= v), `[${lang}] Sortierung nach Größe`);
    await shot(`75_sortiert_groesse_${lang}`);
    await win.click('[data-act=sortmenu]'); await win.click('.sortmenu [data-k=old]'); await win.waitForTimeout(400);
    const ds = await win.evaluate(() => S.list.map((m) => m.d)); check(ds.every((v, i) => !i || ds[i - 1] <= v), `[${lang}] Älteste zuerst`);
    await win.click('[data-act=resetfilter]');
    await win.evaluate(() => localStorage.removeItem('sc_albums_demo'));
    await win.setViewportSize({ width: 430, height: 900 }); await win.evaluate(() => showView('feed'));
    const tl = await win.$$('#feed .tile'); await tl[0].click({ button: 'right' }); await tl[1].click(); await shot(`76_schmal_auswahl_${lang}`);
    await win.keyboard.press('Escape'); check(await win.evaluate(() => !S.selecting), `[${lang}] Esc beendet Auswahl`);
    await win.setViewportSize({ width: 1440, height: 900 });
  }
  // Echter Ordner: laufender Abgleich
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de' }));
  await win.evaluate((root) => window.scNative.addLib(root, 'Formate'), lib);
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  await win.evaluate(async () => { const l = (await A.libs()).find((x) => x.name === 'Formate'); await openLib(l.id); showView('feed'); });
  await win.waitForTimeout(2500);
  const n0 = await win.evaluate(() => S.index.items.length);
  const first = path.join('2024-07-14', fs.readdirSync(path.join(lib, '2024-07-14')).find((f) => /\.jpe?g$/i.test(f))); fs.mkdirSync(path.join(lib, 'Neu 2024'));
  fs.copyFileSync(path.join(lib, first), path.join(lib, 'Neu 2024', 'IMG_20240812_153000.jpg'));
  fs.copyFileSync(path.join(lib, first), path.join(lib, 'Neu 2024', 'IMG_20240812_153001.jpg'));
  let ok = false; for (let i = 0; i < 40 && !ok; i++) { await win.waitForTimeout(250); ok = await win.evaluate((n) => S.index.items.length === n + 2, n0); }
  check(ok, 'Neue Dateien erscheinen ohne Neu einlesen');
  const fresh = await win.evaluate(() => [S.fresh.size, document.querySelectorAll('#feed .tile .newb').length, (document.querySelector('.toast') || {}).textContent || '']);
  check(fresh[0] === 2 && fresh[1] === 2, `NEU-Markierung an 2 Kacheln (${fresh[1]}) · Hinweis „${fresh[2]}“`);
  await win.waitForTimeout(300); await win.screenshot({ path: path.join(OUT, '77_ordner_abgleich_neu.png') });
  fs.renameSync(path.join(lib, 'Neu 2024', 'IMG_20240812_153000.jpg'), path.join(lib, 'weg.txt'));
  ok = false; for (let i = 0; i < 40 && !ok; i++) { await win.waitForTimeout(250); ok = await win.evaluate((n) => S.index.items.length === n + 1, n0); }
  check(ok, 'Gelöschte Datei verschwindet ohne Neu einlesen');
  const saved = JSON.parse(fs.readFileSync(path.join(data, 'SnapChronik_Daten', 'libraries', await win.evaluate(() => S.lib), 'index.json'), 'utf8'));
  check(saved.items.length === n0 + 1, 'Index auf der Platte aktualisiert');
  // Abgleich aus: keine Änderung mehr
  await win.evaluate(async () => { await setSetting({ autoSync: false }); await A.watchLib(null); });
  fs.copyFileSync(path.join(lib, first), path.join(lib, 'IMG_20240812_153002.jpg')); await win.waitForTimeout(3000);
  check(await win.evaluate((n) => S.index.items.length === n + 1, n0), 'Ausgeschaltet: kein automatischer Abgleich');
  await win.evaluate(() => showView('settings')); await shot('78_einstellung_abgleich');
  console.log(errors.length ? 'FEHLER:\n' + errors.join('\n') : 'Keine Fehler');
  await app.close(); fs.rmSync(data, { recursive: true, force: true }); fs.rmSync(lib, { recursive: true, force: true });
  process.exit(errors.length ? 1 : 0);
})();
