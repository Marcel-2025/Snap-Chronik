// Klick-Durchlauf der echten Desktop-App (Electron) mit Screenshots.
// Aufruf: xvfb-run -a node tests/e2e.js <Bibliotheks-Ordner> <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path');
const fs = require('fs');
const os = require('os');
const LIB = process.argv[2]; const OUT = process.argv[3] || path.join(__dirname, '..', 'screenshots');
fs.mkdirSync(OUT, { recursive: true });
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, SC_STORE_TEST: '1', TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  const errors = []; win.on('pageerror', (e) => errors.push(String(e))); win.on('console', (m) => { if (m.type() === 'error' && !/status of 404/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(700); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500); await shot('00_sprache_land');
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', langChosen: true })); await win.evaluate(() => location.reload()); await win.waitForTimeout(1500); await shot('01_willkommen');
  // Bibliothek anlegen und einlesen (Ordnerauswahl umgehen)
  const lib = await win.evaluate((root) => window.scNative.addLib(root, 'Meine Fotos'), LIB); await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', langChosen: true }));
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await shot('02_einlesen');
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 });
  await win.waitForTimeout(2500); await shot('03_feed');
  await win.click('[data-act=view][data-v=chron]'); await shot('04_chronik');
  await win.click('[data-act=view][data-v=back]'); await shot('05_rueckblick');
  await win.click('[data-act=view][data-v=map]'); await win.waitForTimeout(1500); await shot('06_karte');
  await win.click('[data-act=view][data-v=albums]'); await shot('07_alben');
  await win.click('[data-act=view][data-v=check]'); await shot('08_pruefen');
  await win.click('[data-act=view][data-v=stats]'); await shot('09_statistik_gratis');
  await win.click('[data-act=view][data-v=snap]'); await shot('10_snapchat_daten');
  await win.click('[data-act=view][data-v=shop]'); await shot('11_shop');
  // Skin-Vorschau (30 s) ohne Kauf
  await win.click('.skin[data-id=aurora]'); await win.waitForTimeout(500); await shot('12_skin_vorschau');
  await win.click('#previewbar [data-act=stoppreview]');
  // Großansicht
  await win.click('[data-act=view][data-v=feed]'); await win.waitForTimeout(800);
  await win.click('#feed .tile'); await win.waitForTimeout(800); await win.keyboard.press('i'); await shot('13_grossansicht');
  await win.keyboard.press('Escape');
  // Premium per Test-Store kaufen
  await win.click('[data-act=view][data-v=shop]'); await win.click('[data-act=buy][data-id=mc_lifetime]'); await win.waitForTimeout(1500); await shot('14_premium_gekauft');
  await win.click('[data-act=view][data-v=stats]'); await shot('15_statistik_premium');
  await win.click('[data-act=view][data-v=back]'); await win.click('.story.wrap'); await win.waitForTimeout(5800); await shot('16_wrapped');
  await win.keyboard.press('Escape');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=neon]'); await win.waitForTimeout(600); await win.click('[data-act=view][data-v=feed]'); await shot('17_skin_neon');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=kirschbluete]'); await win.click('[data-act=view][data-v=chron]'); await shot('18_skin_kirschbluete');
  // ---- 1.1.0 ----
  await win.click('[data-act=view][data-v=cal]'); await win.evaluate(() => calJump(S.index.items.find((m) => m.t === 'p').day)); await win.waitForTimeout(400); await shot('23_kalender_damals_heute');
  await win.click('[data-act=calnav][data-d="-1"]'); await shot('24_kalender_vormonat');
  await win.click('[data-act=view][data-v=settings]'); await win.click('[data-act=trans][data-k=zoom]'); await shot('25_einstellungen_zweispaltig');
  await win.click('[data-act=view][data-v=feed]'); await win.click('#feed .tile'); await win.waitForTimeout(500); await win.keyboard.press(' '); await win.waitForTimeout(450); await shot('26_diashow_zoom_uebergang');
  await win.keyboard.press('Escape');
  await win.click('nav [data-act=frame]'); await win.waitForTimeout(2600); await shot('27_bilderrahmen'); await win.keyboard.press('Escape'); await win.waitForTimeout(300);
  await win.click('[data-act=view][data-v=shop]'); await win.click('[data-act=buy][data-id=mc_pack_natur]'); await win.waitForTimeout(1200); await shot('28_shop_natur_gekauft');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=herbst]'); await win.click('[data-act=view][data-v=cal]'); await shot('29_skin_herbst_kalender');
  await win.click('[data-act=view][data-v=settings]'); await win.click('[data-act=sw][data-k=seasonal]'); await win.waitForTimeout(400); await shot('30_saison_design');
  await win.click('[data-act=sw][data-k=seasonal]'); await win.click('#skingrid2 .skin[data-id=sonne]');
  await win.click('[data-act=sw][data-k=frameClock]').catch(() => {}); await win.click('[data-act=sw][data-k=frameClock]').catch(() => {});
  for (const [w, h, n] of [[1280, 800, '31_tablet_quer'], [800, 1280, '32_tablet_hoch'], [891, 411, '33_handy_quer']]) {
    await win.setViewportSize({ width: w, height: h });
    await win.evaluate(() => showView('cal')); await shot(n + '_kalender');
    await win.evaluate(() => showView('feed')); await shot(n + '_feed');
    await win.evaluate(() => { openLb(S.list, S.list[0]); document.querySelector('#lb').classList.add('info'); renderAside(lb.list[lb.i]); }); await shot(n + '_info');
    await win.keyboard.press('Escape');
    await win.evaluate(() => showView('settings')); await shot(n + '_einstellungen');
  }
  await win.evaluate(() => { document.body.classList.add('touch'); showView('cal'); }); await win.setViewportSize({ width: 1280, height: 800 }); await shot('34_touch_modus');
  await win.evaluate(() => document.body.classList.remove('touch'));
  await win.setViewportSize({ width: 1440, height: 900 });
  // Handy-Freigabe (Premium)
  await win.click('[data-act=phone]'); await win.waitForTimeout(800); await shot('19_aufs_handy');
  const link = await win.evaluate(() => (document.querySelector('.modal code') || {}).textContent || '');
  await win.click('.modal [data-act=closemodal]');
  // Handy-Format
  await win.setViewportSize({ width: 412, height: 880 }); await win.click('[data-act=view][data-v=feed]'); await shot('20_schmal_feed');
  // Handy-Ansicht über den eingebauten Server im echten Browser (Handy-Format)
  const ph = await win.evaluate(async () => { const r = await window.scNative.phoneStart(); const s = await window.scNative.settingsGet(); return { port: r.port, key: s.phoneKey }; });
  const { chromium, devices } = require('playwright'); const br = await chromium.launch(); const ctx = await br.newContext({ ...devices['Pixel 7'] }); const pg = await ctx.newPage();
  const perr = []; pg.on('pageerror', (e) => perr.push(String(e)));
  const denied = await (await pg.request.get(`http://127.0.0.1:${ph.port}/api/libraries`, { headers: { 'x-forwarded-for': '1.2.3.4' } })).status();
  await pg.goto(`http://127.0.0.1:${ph.port}/?k=${ph.key}`); await pg.waitForTimeout(3000); await pg.screenshot({ path: path.join(OUT, '21_handy_ueber_wlan.png') });
  await pg.evaluate(() => showView('chron')); await pg.waitForTimeout(1200); /* seit 1.4.0 unten nur 4 Bereiche */ await pg.screenshot({ path: path.join(OUT, '22_handy_chronik.png') });
  console.log('Handy-Ansicht Fehler:', perr.length ? perr : 'keine'); await br.close();
  console.log('Handy-Link:', link);
  console.log('Fehler in der Oberfläche:', errors.length ? errors : 'keine');
  await app.close();
  fs.writeFileSync(path.join(OUT, '_phone_link.txt'), link);
})().catch((e) => { console.error(e); process.exit(1); });
