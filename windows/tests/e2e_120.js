// Klick-Durchlauf 1.2.0 (Social-Daten, Scroll-Leiste, Karte, Lautstärke). Aufruf: xvfb-run -a node tests/e2e_120.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const OUT = process.argv[2] || path.join(__dirname, '..', 'screenshots_120'); fs.mkdirSync(OUT, { recursive: true });
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, SC_STORE_TEST: '1', TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  const errors = []; win.on('pageerror', (e) => errors.push(String(e))); win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND/.test(m.text())) errors.push(m.text()); });
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(900); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForTimeout(1500);
  await win.evaluate(() => window.scNative.settingsSet({ lang: 'de', skin: 'sonne', welcomed: true, langChosen: true }));
  // Echte Bibliothek aus dem HTML-Fixture (Instagram + Facebook)
  await win.evaluate((root) => window.scNative.addLib(root, 'Social-Test'), path.join(__dirname, 'fixture_social'));
  await win.evaluate(() => location.reload()); await win.waitForTimeout(1200);
  await win.waitForSelector('.modal #ring', { state: 'detached', timeout: 120000 }).catch(() => {});
  await win.waitForTimeout(1500);
  await win.evaluate(() => { document.querySelectorAll('.modal').forEach((m) => m.remove()); showView('social'); }); await win.waitForTimeout(1500); await shot('40_social_fixture_gratis');
  const fx = await win.evaluate(() => ({ n: soc.d && soc.d.exports.length, p: soc.d && soc.d.exports.map((e) => e.platform + ':' + e.owner + ':' + Object.keys(e.people).join(',')) }));
  console.log('Fixture:', JSON.stringify(fx));
  // Demo mit vielen Daten
  await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(800);
  await win.evaluate(() => showView('social')); await shot('41_social_demo_gratis');
  await win.click('[data-act=soctab][data-k=people]'); await shot('42_social_personen_gesperrt');
  await win.click('[data-act=view][data-v=shop]'); await shot('43_shop_social');
  await win.click('[data-act=buy][data-id=mc_lifetime]'); await win.waitForTimeout(1500);
  await win.evaluate(() => showView('social')); await win.click('[data-act=soctab][data-k=overview]'); await shot('44_social_instagram_ueberblick');
  await win.click('[data-act=soclist][data-k=notBack]'); await shot('45_social_folgen_nicht_zurueck');
  await win.click('[data-act=soctab][data-k=chats]'); await win.click('.socchat .th'); await win.waitForTimeout(500); await shot('46_social_chats');
  await win.click('[data-act=soctab][data-k=all]'); await shot('47_social_alle_daten');
  await win.click('.secitem'); await win.waitForTimeout(500); await shot('48_social_datenseite');
  await win.click('[data-act=socexp][data-i="1"]'); await shot('49_social_facebook');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=insta]'); await win.evaluate(() => { soc.ei = 0; soc.tab = 'overview'; showView('social'); }); await shot('50_skin_instagram');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=fbhell]'); await win.evaluate(() => { soc.ei = 1; soc.tab = 'people'; soc.list = 'friends'; showView('social'); }); await shot('51_skin_facebook_hell');
  await win.click('[data-act=view][data-v=settings]'); await win.click('#skingrid2 .skin[data-id=sonne]');
  // Fixture mit Premium: Chat und Datenseite aus echtem HTML
  await win.evaluate(async () => { const l = (await A.libs())[0]; await openLib(l.id); soc.lib = null; showView('social'); }); await win.waitForTimeout(1500);
  await win.evaluate(() => { soc.ei = soc.d.exports.findIndex((e) => e.platform === 'insta'); soc.tab = 'chats'; renderSocial(); }); await win.click('.socchat .th').catch(() => {}); await win.waitForTimeout(800); await shot('52_social_fixture_chat');
  const msgs = await win.evaluate(() => soc.thread && soc.thread.msgs && soc.thread.msgs.map((m) => m.text)); console.log('Chat:', JSON.stringify(msgs));
  // Weitere 1.2.0-Ansichten (Demo)
  await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(800);
  await win.evaluate(() => showView('feed')); await shot('53_feed_ganze_bilder_monate');
  await win.evaluate(() => showView('map')); await win.waitForTimeout(1500); await shot('54_karte_pins');
  await win.evaluate(() => { const c = document.querySelector('#mapc, canvas'); }); 
  await win.evaluate(() => { openLb(S.list.filter((m) => m.t === 'v'), S.list.find((m) => m.t === 'v')); }); await win.waitForTimeout(600); await shot('55_video_lautstaerke');
  await win.keyboard.press('Escape');
  for (const [w, h, n] of [[1280, 800, '56_tablet_quer'], [800, 1280, '57_tablet_hoch'], [412, 880, '58_handy_hoch']]) { await win.setViewportSize({ width: w, height: h }); await win.evaluate(() => { soc.ei = 0; soc.tab = 'overview'; showView('social'); }); await shot(n + '_social'); }
  await win.setViewportSize({ width: 412, height: 880 }); await win.evaluate(() => { soc.tab = 'chats'; renderSocial(); }); await win.click('.socchat .th').catch(() => {}); await shot('59_handy_hoch_chats');
  console.log(errors.length ? 'FEHLER:\n' + errors.join('\n') : 'Keine Fehler in der Konsole');
  await app.close();
})();
