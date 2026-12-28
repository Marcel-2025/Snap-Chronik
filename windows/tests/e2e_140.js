// Klick-Durchlauf 1.4.0: Sprache & Land beim ersten Start, alle 8 Sprachen. Aufruf: xvfb-run -a node tests/e2e_140.js <Ausgabe-Ordner>
const { _electron: electron } = require('playwright');
const path = require('path'); const fs = require('fs'); const os = require('os');
const OUT = process.argv[2] || path.join(__dirname, '..', 'screenshots_140'); fs.mkdirSync(OUT, { recursive: true });
(async () => {
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'scdata-'));
  const app = await electron.launch({ executablePath: require('electron'), args: [path.join(__dirname, '..'), '--no-sandbox', '--lang=pt-BR'], env: { ...process.env, PORTABLE_EXECUTABLE_DIR: data, SC_STORE_TEST: '1', TZ: 'Europe/Berlin' } });
  const win = await app.firstWindow();
  const errors = []; win.on('pageerror', (e) => errors.push(String(e.stack || e).split('\n').slice(0, 3).join(' | '))); win.on('console', (m) => { if (m.type() === 'error' && !/status of 404|ERR_FILE_NOT_FOUND|net::ERR/.test(m.text())) errors.push(m.text()); });
  const check = (ok, msg) => { if (!ok) errors.push(msg); console.log((ok ? '✓ ' : '✗ ') + msg); };
  await win.setViewportSize({ width: 1440, height: 900 });
  const shot = async (n) => { await win.waitForTimeout(700); await win.screenshot({ path: path.join(OUT, n + '.png') }); console.log('📸 ' + n); };
  await win.waitForSelector('.langpick', { timeout: 15000 }).catch(() => {});
  const pre = await win.evaluate(() => [getLang(), getCountry(), !!document.querySelector('.langpick')]);
  check(pre[2], 'Auswahl Sprache & Land beim ersten Start');
  check(pre[0] === 'pt' && pre[1] === 'BR', `Vorauswahl nach Gerät (pt-BR): ${pre[0]}-${pre[1]}`);
  await shot('90_sprache_land_pt');
  await win.click('.langpick [data-l=pl]'); await win.waitForTimeout(300);
  check(await win.evaluate(() => /Język i kraj/.test(document.querySelector('.langpick').innerText) && getCountry() === 'PL'), 'Wechsel auf Polnisch: Text und Land');
  await shot('91_sprache_land_pl');
  await win.selectOption('#lpcc', 'DE'); check(await win.evaluate(() => getLocale() === 'pl-DE'), 'Land frei wählbar');
  await win.click('.langpick [data-l=fr]'); await win.click('#lpok'); await win.waitForTimeout(800);
  const st = await win.evaluate(() => window.scNative.settingsGet());
  check(st.lang === 'fr' && st.langChosen === true, 'Gespeichert: ' + st.lang + '-' + st.country);
  await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  await win.evaluate(() => openLib(A.DEMO_ID)); await win.waitForTimeout(1500);
  for (const l of ['de', 'en', 'es', 'fr', 'it', 'nl', 'pl', 'pt']) {
    await win.evaluate((x) => { setLang(x); buildChrome(); applyFilter(); showView('feed'); }, l);
    await shot(`92_fotos_${l}`);
    const bad = await win.evaluate(() => { const txt = document.querySelector('nav').innerText + ' ' + document.querySelector('#chips').innerText; return getLang() === 'de' ? '' : ['Einstellungen', 'Rückblick', 'Favoriten', 'mit Sticker'].filter((w) => txt.includes(w)).join(','); });
    check(!bad, `[${l}] keine deutschen Reste in Navigation/Filtern ${bad}`);
    await win.evaluate(() => showView('settings')); await shot(`93_einstellungen_${l}`);
    await win.evaluate(() => showView('shop')); await shot(`94_shop_${l}`);
  }
  await win.evaluate(() => { setLang('pl', 'PL'); applyFilter(); showView('feed'); }); const d = await win.evaluate(() => document.querySelector('#feed .day h3').innerText);
  check(/listopada|października|grudnia|stycznia|lutego|marca|kwietnia|maja|czerwca|lipca|sierpnia|września/.test(d), 'Polnisches Datum: ' + d);
  await win.evaluate(() => { setLang('fr', 'FR'); showView('settings'); });
  await win.click('[data-act=langpick]'); await win.waitForTimeout(300); check(await win.evaluate(() => !!document.querySelector('.langpick #lpx')), 'Auswahl aus den Einstellungen (mit Abbrechen)');
  await win.click('#lpx');
  // Feedback, Über, Unterstützen (1.4.0)
  for (const l of ['de', 'pl']) {
    await win.evaluate((x) => { document.querySelectorAll('.modal').forEach((m) => m.remove()); setLang(x); showView('settings'); A.openLink = (u) => { window.__link = u; }; A.clipWrite = async (t) => { window.__clip = t; }; }, l);
    await win.click('[data-act=feedback]'); await win.waitForTimeout(300);
    check(await win.evaluate(() => !!document.querySelector('.modal.feedback #fbt')), `[${l}] Feedback-Dialog öffnet`);
    await win.click('.modal.feedback .fbk .chip:nth-child(2)'); await win.fill('#fbt', 'Test 123'); await win.fill('#fbm', 'a@b.de');
    await shot(`95_feedback_${l}`);
    await win.click('#fbs'); await win.waitForTimeout(200);
    const link = await win.evaluate(() => decodeURIComponent(window.__link || ''));
    check(link.startsWith('mailto:flondy.dev@gmail.com?subject=[Snap Chronik ') && link.includes('Test 123') && link.includes('a@b.de') && link.includes('Windows'), `[${l}] Feedback-Mail: ${link.slice(0, 70)}`);
    await win.click('[data-act=about]'); await win.waitForTimeout(300);
    check(await win.evaluate(() => document.querySelectorAll('.modal [data-act=extlink]').length >= 12), `[${l}] Über-Dialog mit Links`);
    await shot(`96_ueber_${l}`);
    await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
    await win.click('[data-act=support]'); await win.waitForTimeout(300);
    check(await win.evaluate(() => [...document.querySelectorAll('.modal [data-act=extlink]')].some((b) => /paypal/.test(b.dataset.u))), `[${l}] Unterstützen (PayPal/Patreon, nur Windows)`);
    await shot(`97_unterstuetzen_${l}`);
    await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
    await win.click('[data-act=shareapp]'); await win.waitForTimeout(600);
    // 1.4.2: App teilen öffnet die große Teilen-Ansicht (§8); der Text enthält den Store-Link
    check(await win.evaluate(() => /apps\.microsoft\.com|play\.google\.com/.test((document.querySelector('.sharebox #sh_txt') || {}).value || '')), `[${l}] App teilen zeigt Text mit Store-Link`);
    await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
    // Layout: keine Überläufe im Dialog
    await win.click('[data-act=feedback]'); await win.waitForTimeout(200);
    check(await win.evaluate(() => { const b = document.querySelector('.modal .box'); return b.scrollWidth <= b.clientWidth + 1; }), `[${l}] Feedback-Dialog ohne seitlichen Überlauf`);
    await win.evaluate(() => document.querySelectorAll('.modal').forEach((m) => m.remove()));
  }
  // Gedrückt halten und ziehen (wie in einer Galerie)
  await win.evaluate(() => { document.querySelectorAll('.modal').forEach((m) => m.remove()); setLang('de', 'DE'); buildChrome(); applyFilter(); showView('feed'); });
  await win.waitForTimeout(800);
  const tb = await win.$$eval('#feed .tile', (ts) => ts.slice(0, 8).map((t) => { const r = t.getBoundingClientRect(); return [r.x + r.width / 2, r.y + r.height / 2]; }));
  await win.mouse.move(tb[0][0], tb[0][1]); await win.mouse.down(); await win.waitForTimeout(700);
  await win.mouse.move(tb[3][0], tb[3][1], { steps: 5 }); await win.mouse.move(tb[6][0], tb[6][1], { steps: 5 }); await win.waitForTimeout(200);
  await shot('95_ziehen_auswahl'); await win.mouse.up();
  const ns = await win.evaluate(() => [S.sel.size, S.list.slice(0, 7).every((m) => S.sel.has(m.id))]);
  check(ns[0] === 7 && ns[1], `Gedrückt halten + ziehen markiert 7 (${ns[0]})`);
  await win.mouse.move(tb[2][0], tb[2][1]); await win.mouse.down(); await win.waitForTimeout(700); await win.mouse.move(tb[4][0], tb[4][1], { steps: 4 }); await win.mouse.up();
  check(await win.evaluate(() => S.sel.size === 4), 'Ziehen über markierte wählt ab (' + (await win.evaluate(() => S.sel.size)) + ')');
  console.log(errors.length ? 'FEHLER:\n' + errors.join('\n') : 'Keine Fehler');
  await app.close(); fs.rmSync(data, { recursive: true, force: true }); process.exit(errors.length ? 1 : 0);
})();
