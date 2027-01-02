// Snap Chronik – Selbsttest (node tests/selftest.js). Läuft ohne Electron.
process.env.TZ = process.env.TZ || 'Europe/Berlin';
const assert = require('assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const http = require('http');
const core = require('../src/core');
const scanner = require('../src/scanner');
const tools = require('../src/tools');
const phone = require('../src/phone');
const development = require('../src/development');
const library = require('../src/library');

let pass = 0, fail = 0, skipped = 0;
const offline = process.argv.includes('--offline');
async function test(name, fn, { network = false } = {}) {
  if (network && offline) { skipped++; console.log('  SKIP ' + name + ' (--offline)'); return; }
  try { await fn(); pass++; console.log('  ✓ ' + name); }
  catch (e) { fail++; console.log('  ✗ ' + name + '\n    ' + (e && e.stack || e).split('\n').slice(0, 3).join('\n    ')); }
}
const FIX = path.join(__dirname, 'fixture');

(async () => {
  console.log('Kern');
  await test('Ordner-Zeitraum: einzelner Tag', () => assert.deepStrictEqual(core.parseFolderRange('Affenberg mit Jenny (3. Aug. 2017)'), { from: '2017-08-03', to: '2017-08-03' }));
  await test('Ordner-Zeitraum: 14.–22. Mai 2017', () => assert.deepStrictEqual(core.parseFolderRange('Mit Jenny Holy (14.–22. Mai 2017)'), { from: '2017-05-14', to: '2017-05-22' }));
  await test('Ordner-Zeitraum: 19. Juni – 16. Aug. 2018', () => assert.deepStrictEqual(core.parseFolderRange('Freibad (19. Juni – 16. Aug. 2018)'), { from: '2018-06-19', to: '2018-08-16' }));
  await test('Ordner-Zeitraum: 21.07.2015', () => assert.deepStrictEqual(core.parseFolderRange('Hip Hop Open (21.07.2015)'), { from: '2015-07-21', to: '2015-07-21' }));
  await test('Ordner-Zeitraum: Monat (Okt. 2019)', () => assert.deepStrictEqual(core.parseFolderRange('Da fing es an (Okt. 2019)'), { from: '2019-10-01', to: '2019-10-31' }));
  await test('Ordner-Zeitraum: nur Jahre', () => assert.deepStrictEqual(core.parseFolderRange('Ganze Zeit (2013 - 2014)'), { from: '2013-01-01', to: '2014-12-31' }));
  await test('Ordner-Zeitraum: ohne Jahr mit Kontext', () => assert.deepStrictEqual(core.parseFolderRange('Fotos (2. Aug. – 20. Sept.)', 2024), { from: '2024-08-02', to: '2024-09-20' }));
  await test('Ordner-Zeitraum: kein Datum', () => assert.strictEqual(core.parseFolderRange('Snowboarden Urlaub'), null));
  await test('Datum aus Dateiname', () => {
    assert.strictEqual(core.dateFromFilename('IMG_20170803_142233.jpg'), '2017-08-03 14:22:33');
    assert.strictEqual(core.dateFromFilename('Screenshot_2019-01-02-10-11-12.png'), '2019-01-02 10:11:12');
    assert.strictEqual(core.dateFromFilename('IMG-20170803-WA0001.jpg'), '2017-08-03 12:00:00');
    assert.strictEqual(core.dateFromFilename('Urlaub.jpg'), null);
  });
  await test('Snapchat-Namen (Original und sortiert)', () => {
    const a = core.snapName('2020-01-31_8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg'); assert.strictEqual(a.key, '8ed99118'); assert.strictEqual(a.kind, 'main');
    assert.strictEqual(core.snapName('2026-01-16_F22E1771-4891-4647-99E0-05EBCBD614A4-overlay.png').kind, 'overlay');
    const b = core.snapName('2020-01-31_14-20-00_8ed99118.mp4'); assert.strictEqual(b.key, '8ed99118');
  });
  await test('Datum prüfen gegen Ordner', () => {
    assert.strictEqual(core.checkDate('2017-08-03 14:00:00', 'exif', ['X', 'Affenberg (3. Aug. 2017)']).status, 'ok');
    assert.strictEqual(core.checkDate('2015-05-01 10:00:00', 'exif', ['Affenberg (3. Aug. 2017)']).status, 'folder');
    assert.strictEqual(core.checkDate('2017-08-05 10:00:00', 'exif', ['Affenberg (3. Aug. 2017)']).status, 'ok'); // ±3 Tage
    assert.strictEqual(core.checkDate('2017-08-03 10:00:00', 'mtime', ['A']).status, 'none');
    assert.strictEqual(core.checkDate('2019-01-01 10:00:00', 'exif', ['Datum passt nicht']).status, 'flagged');
  });
  await test('Sortier-Ziel', () => {
    assert.strictEqual(core.sortedTarget('2020-01-31 14:23:05', '2020-01-31_8ed99118-257d-6c73-46d6-6e82cca529d4-main.mp4', 'de'), '2020/2020-01 Januar/2020-01-31_14-23-05_8ed99118.mp4');
    assert.strictEqual(core.sortedTarget('2017-08-03 14:00:00', 'IMG_0001.JPG', 'en'), '2017/2017-08 August/2017-08-03_14-00-00_IMG_0001.jpg');
  });
  await test('Suche', () => {
    const it = { day: '2020-01-31', t: 'v', o: 'x', lat: 1, album: 'Gardasee' };
    assert(core.matchQuery(it, '31.01.2020')); assert(core.matchQuery(it, '01.2020')); assert(core.matchQuery(it, 'januar 2020')); assert(core.matchQuery(it, 'January 2020'));
    assert(core.matchQuery(it, 'video sticker')); assert(core.matchQuery(it, 'garda')); assert(!core.matchQuery(it, 'foto'));
  });
  await test('Käufe → Pakete', () => {
    assert.deepStrictEqual(core.entitlements([]), { premium: false, packs: ['free'] });
    const e = core.entitlements(['premium_abo']); assert(e.premium && e.packs.includes('neon') && !e.packs.includes('retro'));
    assert(core.entitlements(['mc_pack_retro']).packs.includes('retro')); assert(!core.entitlements(['mc_pack_retro']).premium);
    assert(core.allowed('wrapped', core.entitlements(['mc_lifetime']))); assert(!core.allowed('wrapped', core.entitlements([]))); assert(core.allowed('feed', core.entitlements([])));
  });
  await test('Dev-Entitlements und Paket-Schutz', () => {
    const env = { SC_PREMIUM_DEV: '1', SC_STORE_TEST: '1' };
    const devOwned = development.premiumDevOwned({ isPackaged: false }, env);
    assert.deepStrictEqual(devOwned, development.DEV_OWNED);
    const devEnt = core.entitlements(devOwned);
    assert(devEnt.premium);
    assert(['retro', 'neon', 'natur'].every((pack) => devEnt.packs.includes(pack)));
    assert.deepStrictEqual(development.premiumDevOwned({ isPackaged: true }, env), []);
    assert.strictEqual(development.storeTestEnabled({ isPackaged: true }, env), false);
    assert.strictEqual(development.storeTestEnabled({ isPackaged: false }, env), true);
  });
  await test('1.4.1: Pro-Test nur im Test-Build, nie im Release', () => {
    const pkg = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'package.json'), 'utf8'));
    const msix = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'electron-builder.msix.json'), 'utf8'));
    const tcfg = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'electron-builder.test.json'), 'utf8'));
    assert.strictEqual(development.isTestBuild(pkg), false, 'Release-package.json darf kein scTestBuild haben');
    assert.ok(!JSON.stringify(pkg.build).includes('scTestBuild') && !JSON.stringify(msix).includes('scTestBuild'), 'Release/Store-Konfiguration ohne Test-Schalter');
    assert.strictEqual(tcfg.extraMetadata.scTestBuild, true); assert.notStrictEqual(tcfg.appId, pkg.build.appId); assert.ok(!tcfg.appx);
    const pk = { isPackaged: true };
    assert.deepStrictEqual(development.premiumDevOwned(pk, {}, { testBuild: false, devPro: true }), []);
    assert.deepStrictEqual(development.premiumDevOwned(pk, {}, { testBuild: true, devPro: false }), []);
    assert.ok(core.entitlements(development.premiumDevOwned(pk, {}, { testBuild: true, devPro: true })).premium);
    const app = fs.readFileSync(path.join(__dirname, '..', 'renderer', 'app.js'), 'utf8');
    assert.ok(/devpro: async \(\) => \{ if \(!S\.info\.testBuild\) return;/.test(app), 'Schalter nur im Test-Build');
  });
  await test('1.4.1: Sofort-Vorschau aus EXIF (Drehung, Ränder abgelehnt)', () => {
    const imgsize = require('../src/imgsize'); const d = path.join(__dirname, 'fixture_exif');
    assert.deepStrictEqual(imgsize.sizeOfBuffer(imgsize.exifThumb(path.join(d, 'quer_normal.jpg'))), { w: 160, h: 120 });
    assert.deepStrictEqual(imgsize.sizeOfBuffer(imgsize.exifThumb(path.join(d, 'hoch_gedreht.jpg'))), { w: 120, h: 160 });
    assert.strictEqual(imgsize.exifThumb(path.join(d, 'hoch_mit_raendern.jpg')), null);
    assert.strictEqual(imgsize.exifThumb(path.join(__dirname, 'selftest.js')), null);
  });
  await test('1.4.1: Ordner ausblenden und Ordner-Baum', () => {
    const it = [{ rel: 'Bilder/Screenshots/a.png' }, { rel: 'Bilder/Screenshots/alt/b.png' }, { rel: 'Bilder/Screenshots2/c.png' }, { rel: 'Bilder/Urlaub/2019/d.jpg' }, { rel: 'e.jpg' }, { rel: 'Bilder\\Urlaub\\f.jpg' }];
    assert.strictEqual(core.dirOf('Bilder/Urlaub/2019/d.jpg'), 'Bilder/Urlaub/2019'); assert.strictEqual(core.dirOf('e.jpg'), '');
    assert.ok(core.isHidden('Bilder/Screenshots/alt/b.png', ['Bilder/Screenshots'])); assert.ok(!core.isHidden('Bilder/Screenshots2/c.png', ['Bilder/Screenshots']));
    assert.ok(!core.isHidden('e.jpg', ['Bilder'])); assert.ok(!core.isHidden('Bilder/x.jpg', ['']));
    assert.ok(core.inFolder('Bilder/Urlaub/2019/d.jpg', 'Bilder/Urlaub')); assert.ok(!core.inFolder('Bilder/Urlaub2/d.jpg', 'Bilder/Urlaub'));
    const tree = core.folderTree(it); assert.deepStrictEqual(tree.map((n) => [n.name, n.count]), [['Bilder', 5]]);
    assert.deepStrictEqual(tree[0].children.map((n) => [n.name, n.count]), [['Screenshots', 2], ['Screenshots2', 1], ['Urlaub', 2]]);
    assert.deepStrictEqual(core.visibleFolders(tree, new Set()).map((e) => e.node.path), ['Bilder']);
    assert.deepStrictEqual(core.visibleFolders(tree, new Set(['Bilder', 'Bilder/Urlaub'])).map((e) => e.depth + ':' + e.node.path), ['0:Bilder', '1:Bilder/Screenshots', '1:Bilder/Screenshots2', '1:Bilder/Urlaub', '2:Bilder/Urlaub/2019']);
  });
  await test('Bibliothek: Ordner wechseln', () => {
    const libs = [{ id: 'a', name: 'Urlaub', root: 'C:\\Alt', count: 3 }, { id: 'b', name: 'Familie', root: 'C:\\Familie' }];
    assert.deepStrictEqual(library.changeLibrary(libs, 'a', 'C:\\Neu'), { id: 'a', name: 'Urlaub', root: 'C:\\Neu', count: 3 });
    assert.strictEqual(library.changeLibrary(libs, 'a', ''), null);
    assert.strictEqual(library.changeLibrary(libs, 'missing', 'C:\\Neu'), null);
  });
  await test('Skins: Gratis, Premium-Rückfall, Vorschau', () => {
    const cfg = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'renderer', 'shared', 'skins.json'), 'utf8'));
    assert.strictEqual(cfg.skins.length, 28); assert.strictEqual(new Set(cfg.skins.map((s) => s.id)).size, 28);
    const free = core.entitlements([]);
    assert.strictEqual(core.effectiveSkin(cfg, null, free, true).id, 'sonne');
    assert.strictEqual(core.effectiveSkin(cfg, null, free, false).id, 'hell');
    assert.strictEqual(core.effectiveSkin(cfg, 'neon', free, true).id, 'sonne');
    assert.strictEqual(core.effectiveSkin(cfg, 'kirschbluete', free, true).id, 'hell');
    assert.strictEqual(core.effectiveSkin(cfg, 'neon', free, true, 'neon').id, 'neon');
    assert.strictEqual(core.effectiveSkin(cfg, 'polaroid', core.entitlements(['mc_lifetime']), true).id, 'hell'); // Retro nicht in Premium
    assert.strictEqual(core.effectiveSkin(cfg, 'polaroid', core.entitlements(['pack_retro']), true).id, 'polaroid');
    for (const s of cfg.skins) for (const k of ['bg', 'panel', 'panel2', 'line', 'fg', 'muted', 'acc', 'onAcc', 'acc2']) assert(/^#[0-9A-F]{6}$/i.test(s[k]), s.id + '.' + k);
  });

  console.log('Einlesen');
  let res;
  await test('Fixture einlesen', async () => { res = await scanner.scan(FIX); assert.strictEqual(res.items.length, 9, 'Anzahl ' + res.items.length); });
  const by = (end) => res.items.find((x) => x.rel.endsWith(end));
  await test('Thumbs-Ordner wird übersprungen', () => assert(!res.items.some((x) => x.rel.includes('/Thumbs/'))));
  await test('Snapchat: Datum/Ort aus JSON, Ort 0,0 ignoriert', () => {
    const v = by('-main.mp4'); assert.strictEqual(v.src, 'snap'); assert.strictEqual(v.d, '2026-04-08 18:50:49'); assert.strictEqual(v.lat, 47.99501); assert.strictEqual(v.t, 'v');
    const p = by('8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg'); assert.strictEqual(p.src, 'snap'); assert.strictEqual(p.d, '2020-01-31 14:20:00'); assert.strictEqual(p.lat, undefined);
  });
  await test('Snapchat: Sticker zugeordnet (Großbuchstaben-ID)', () => { const p = by('614A4-main.jpg'); assert(p.o && p.o.endsWith('-overlay.png')); assert.strictEqual(p.d, '2026-01-16 04:22:00'); });
  await test('Snapchat-Daten erkannt', () => assert.strictEqual(res.snap.dataDir, 'Snapchat/json'));
  await test('EXIF-Datum + Album aus Ordnername', () => { const a = by('IMG_0001.jpg'); assert.strictEqual(a.src, 'exif'); assert.strictEqual(a.d, '2017-08-03 14:00:00'); assert.strictEqual(a.album, 'Affenberg mit Jenny (3. Aug. 2017)'); assert(!a.c); });
  await test('Datum passt nicht zum Ordner', () => { const a = by('IMG_0002.jpg'); assert.strictEqual(a.c, 'folder'); assert.deepStrictEqual(a.cr, ['2017-08-03', '2017-08-03']); });
  await test('Kein Datum → in Ordner-Zeitraum, bleibt markiert', () => { const a = by('IMG_0003.jpg'); assert.strictEqual(a.c, 'none'); assert.strictEqual(a.src, 'folder'); assert.strictEqual(a.d, '2017-08-03 12:00:00'); });
  await test('Markierter Ordner', () => assert.strictEqual(by('IMG_0004.jpg').c, 'flagged'));
  await test('Datum aus Dateiname', () => { const a = by('IMG_20190612_101112.jpg'); assert.strictEqual(a.src, 'name'); assert.strictEqual(a.d, '2019-06-12 10:11:12'); });
  await test('Video-Datum aus mvhd', async () => { const d = await scanner.mp4Created(path.join(FIX, 'Snapchat/Videos/2026-04-08_7ae05963-9fb5-4eb4-ecc9-41ae9850e9cd-main.mp4'), 200); assert.strictEqual(d.toISOString(), '2026-04-08T16:50:00.000Z'); });
  await test('Sortiert nach Datum absteigend', () => { for (let i = 1; i < res.items.length; i++) assert(res.items[i - 1].d >= res.items[i].d); });

  console.log('Werkzeuge');
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'sc-'));
  fs.cpSync(FIX, path.join(tmp, 'src'), { recursive: true });
  const root = path.join(tmp, 'src');
  await test('Reparatur-Vorschläge', () => {
    assert.strictEqual(tools.repairProposal(by('IMG_0003.jpg')).date, '2017-08-03 12:00:00');
    assert.strictEqual(tools.repairProposal(by('8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg')).why, 'Snapchat-Export');
    assert.strictEqual(tools.repairProposal(by('IMG_0001.jpg')), null);
    assert.strictEqual(tools.repairProposal(by('-main.mp4')), null);
  });
  await test('EXIF schreiben (mit Sicherung, Dateidatum bleibt)', async () => {
    const it = by('8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg'); const f = path.join(root, ...it.rel.split('/'));
    const before = fs.statSync(f).mtimeMs; const bk = path.join(tmp, 'backup');
    await tools.writeExifDate(f, '2020-01-31 14:20:00', 47.5, 9.1, bk, it.rel);
    assert(fs.existsSync(path.join(bk, it.rel))); assert.strictEqual(Math.round(fs.statSync(f).mtimeMs / 1000), Math.round(before / 1000));
    const again = await scanner.scan(root); const a = again.items.find((x) => x.rel === it.rel);
    assert.strictEqual(a.src, 'snap'); // Snapchat-JSON hat Vorrang
    const exifr = require('exifr'); const x = await exifr.parse(f, true);
    assert.strictEqual(x.DateTimeOriginal.getFullYear(), 2020); assert(Math.abs(x.latitude - 47.5) < 0.001); assert.deepStrictEqual(x.GPSLongitude, [9, 6, 0]);
  });
  await test('Sortiert kopieren (zweimal → überspringt)', async () => {
    const tgt = path.join(tmp, 'sortiert'); const items = res.items;
    const r1 = await tools.sortCopy(root, items, tgt, 'de', () => {}); assert.strictEqual(r1.copied, 9);
    assert(fs.existsSync(path.join(tgt, '2020', '2020-01 Januar', '2020-01-31_14-20-00_8ed99118.jpg')));
    const r2 = await tools.sortCopy(root, items, tgt, 'de', () => {}); assert.strictEqual(r2.skipped, 9); assert.strictEqual(r2.copied, 0);
  });
  await test('Duplikate finden', async () => { const g = await tools.findDuplicates(root, res.items, () => {}); assert.strictEqual(g.length, 1); assert.strictEqual(g[0].length, 2); });

  console.log('Aufs Handy (Server)');
  await test('Schlüssel, Range, Pfadschutz', async () => {
    const lib = { id: 'abc', name: 'T', root, count: 9 };
    const key = 'testkey12345';
    const srv = await phone.startPhoneServer({ key, rendererDir: path.join(__dirname, '..', 'renderer'), libraries: () => [lib], index: async () => ({ items: res.items }), snap: async () => null, favs: async () => [], thumbDir: () => path.join(tmp, 'thumbs') }, 0);
    try {
    const port = srv.server.address().port;
    const get = (p, headers = {}) => new Promise((ok, reject) => http.get({ host: '127.0.0.1', port, path: p, headers }, (r) => { const b = []; r.on('data', (c) => b.push(c)); r.on('error', reject); r.on('end', () => ok({ status: r.statusCode, headers: r.headers, body: Buffer.concat(b) })); }).on('error', reject));
    const login = await get('/?k=' + key); assert.strictEqual(login.status, 302); assert(String(login.headers['set-cookie']).includes('sck=' + key));
    const ck = { cookie: 'sck=' + key };
    assert.strictEqual((await get('/app/index.html', ck)).status, 200);
    const libs = JSON.parse((await get('/api/libraries', ck)).body); assert.strictEqual(libs[0].id, 'abc'); assert(!('root' in libs[0]), 'Pfad darf nicht ans Handy');
    const rel = res.items.find((x) => x.t === 'v').rel.split('/').map(encodeURIComponent).join('/');
    const part = await get('/m/abc/' + rel, { ...ck, range: 'bytes=4-11' }); assert.strictEqual(part.status, 206); assert.strictEqual(part.body.toString('latin1'), 'ftypisom');
    assert.strictEqual((await get('/m/abc/..%2F..%2Fetc%2Fpasswd', ck)).status, 403);
    assert.strictEqual((await get('/api/libraries', { 'x-sc-key': key })).status, 200, 'Schlüssel per Header (Android)');
    } finally { await new Promise((resolve) => srv.server.close(resolve)); }
  }, { network: true });

  await test('1.1.0: Natur-Paket, Komplett-Paket, Saison-Skin', () => {
    const cfg = JSON.parse(fs.readFileSync(path.join(__dirname, '../renderer/shared/skins.json'), 'utf8'));
    assert.strictEqual(cfg.skins.length, 28); assert.strictEqual(new Set(cfg.skins.map((s) => s.id)).size, 28);
    const alle = core.entitlements(['pack_alle']); assert(['retro', 'neon', 'natur'].every((p) => alle.packs.includes(p)) && !alle.premium);
    assert(core.entitlements(['mc_pack_natur']).packs.includes('natur'));
    assert(!core.entitlements(['premium_unlock']).packs.includes('natur'));
    const prem = core.entitlements(['premium_unlock']);
    assert.strictEqual(core.seasonalSkinId(cfg, 12, prem), 'winter'); assert.strictEqual(core.seasonalSkinId(cfg, 4, prem), 'fruehling');
    assert.strictEqual(core.seasonalSkinId(cfg, 7, prem), 'sonnenuntergang'); assert.strictEqual(core.seasonalSkinId(cfg, 10, prem), 'sand');
    assert.strictEqual(core.seasonalSkinId(cfg, 10, core.entitlements(['premium_unlock', 'pack_natur'])), 'herbst');
    assert(!core.allowed('frame', core.entitlements([]))); assert(core.allowed('seasonal', prem));
  });
  await test('1.1.0: Kalender, Wärme, Damals & heute, Layout', () => {
    const w = core.calendarMonth(2026, 11, { '2026-11-17': 5 });
    assert.strictEqual(w.length, 6); assert.strictEqual(w[0][5], null); assert.strictEqual(w[0][6].day, '2026-11-01'); // 1.11.2026 ist ein Sonntag
    assert.strictEqual(w.flat().find((c) => c && c.day === '2026-11-17').n, 5);
    assert.strictEqual(core.calendarMonth(2021, 2, {}).length, 4); // Februar 2021 beginnt am Montag
    assert.deepStrictEqual([0, 1, 5, 10].map((n) => core.heatLevel(n, 10)), [0, 1, 2, 4]);
    assert.deepStrictEqual(core.sameWeekYears(['2019-11-15', '2020-11-19', '2020-12-30', '2024-11-18', '2025-01-02'], '2026-11-17'), [['2024', ['2024-11-18']], ['2020', ['2020-11-19']], ['2019', ['2019-11-15']]]);
    assert.deepStrictEqual(core.layoutClass(1280, 800), { size: 'expanded', landscape: true });
    assert.deepStrictEqual(core.layoutClass(800, 1280), { size: 'medium', landscape: false });
  });
  await test('1.2.0: Instagram- und Facebook-Export', async () => {
    const r = await scanner.scan(path.join(__dirname, 'fixture_meta'));
    assert.strictEqual(r.items.length, 3);
    const by = (n) => r.items.find((x) => x.rel.endsWith(n));
    const st = by('123456789_story.jpg'), po = by('987.jpg'), fb = by('111.jpg');
    assert.strictEqual(st.src, 'insta'); assert.strictEqual(po.src, 'insta'); assert.strictEqual(fb.src, 'fb');
    assert.strictEqual(st.d, scanner.localStamp(new Date(1620648000 * 1000)));
    assert.strictEqual(po.lat, 47.98); assert.strictEqual(po.lon, 9.11);
    assert.strictEqual(fb.d.slice(0, 10), scanner.localStamp(new Date(1500000000 * 1000)).slice(0, 10));
    assert.strictEqual(r.stats.meta.length, 3);
  });
  await test('1.2.0: Pins, Monatsmarken, Meta-Erkennung', () => {
    assert.strictEqual(core.metaKey('a\\b\\media/stories/202105/X.jpg'), '202105/x.jpg');
    assert.strictEqual(core.metaPlatform('your_instagram_activity/content/stories.json'), 'insta');
    assert.strictEqual(core.metaPlatform('your_facebook_activity/posts/album/0.json'), 'fb');
    assert.strictEqual(core.metaPlatform('Urlaub/data.json'), null);
    assert.deepStrictEqual(core.clusterPins([{ x: 1, y: 1, i: 0 }, { x: 5, y: 5, i: 1 }, { x: 100, y: 5, i: 2 }], 56).map((c) => c.idx), [[0, 1], [2]]);
    assert.deepStrictEqual(core.monthMarks(['2024-05-03', '2024-05-01', '2024-04-30', '2023-12-24']), [{ ym: '2024-05', i: 0 }, { ym: '2024-04', i: 2 }, { ym: '2023-12', i: 3 }]);
  });
  await test('1.2.0: Meta-Datum und HTML-Einträge', () => {
    const d = new Date(core.parseMetaDate('Dez. 24, 2025 6:13 pm')); assert.deepStrictEqual([d.getFullYear(), d.getMonth(), d.getDate(), d.getHours(), d.getMinutes()], [2025, 11, 24, 18, 13]);
    const d2 = new Date(core.parseMetaDate('Mar 2, 2023, 12:05 AM')); assert.deepStrictEqual([d2.getMonth(), d2.getDate(), d2.getHours()], [2, 2, 0]);
    assert.strictEqual(new Date(core.parseMetaDate('Sept. 13, 2023 2:56:21 am')).getSeconds(), 21);
    assert.strictEqual(core.parseMetaDate('kein Datum'), null);
    const b = core.htmlBlocks(fs.readFileSync(path.join(__dirname, 'fixture_social/facebook-Test-26.12.2025-xyz/your_facebook_activity/posts/your_posts__check_ins__photos_and_videos_1.html'), 'utf8'));
    assert.strictEqual(b.length, 1); assert.strictEqual(new Date(b[0].date).getFullYear(), 2015, 'Erstell-Datum statt „aktualisiert“');
    assert.strictEqual(core.socialKind('connections/followers_and_following/followers_2.html'), 'followers');
    assert.strictEqual(core.socialKind('connections/friends/removed_friends.json'), 'removedFriends');
    assert.strictEqual(core.socialKind('your_instagram_activity/likes/liked_posts.html'), null);
    assert.deepStrictEqual(core.peopleOfJson([{ string_list_data: [{ href: 'https://www.instagram.com/a.b', value: 'a.b', timestamp: 1700000000 }] }]), [{ n: 'a.b', t: 1700000000000 }]);
    assert.deepStrictEqual(core.peopleOfJson({ relationships_following: [{ title: 'c_d', string_list_data: [{ href: 'https://www.instagram.com/_u/c_d', timestamp: 1 }] }] }).map((p) => p.n), ['c_d']);
    assert.deepStrictEqual(core.socialDiff(['a', 'B', 'c'], ['b', 'c', 'd']), { added: ['d'], removed: ['a'] });
    assert.strictEqual(core.toCsv([['Name', 'Text'], ['a;b', 'x"y']]), 'Name;Text\r\n"a;b";"x""y"');
    assert.strictEqual(core.decodeHtml('Sommer &amp; &#x1f600; &#039;'), "Sommer & 😀 '");
  });
  await test('1.2.0: Social-Export auslesen (HTML) und Medien datieren', async () => {
    const social = require('../src/social');
    const root = path.join(__dirname, 'fixture_social');
    const ex = await social.findExports(root); assert.deepStrictEqual(ex.map((e) => e.platform).sort(), ['fb', 'insta']);
    const ig = await social.summarize(ex.find((e) => e.platform === 'insta'), root), fb = await social.summarize(ex.find((e) => e.platform === 'fb'), root);
    assert.strictEqual(ig.owner, 'test.user'); assert.deepStrictEqual(ig.people.followers.map((p) => p.n), ['anna.berg', 'max_92', 'lea.art']);
    assert.deepStrictEqual(ig.people.following.map((p) => p.n), ['anna.berg', 'tom.mtb']);
    assert.strictEqual(ig.threads.length, 1); assert.strictEqual(ig.threads[0].n, 2); assert.strictEqual(ig.counts.messages, 2);
    const msgs = await social.thread(ex.find((e) => e.platform === 'insta').dir, ig.threads[0].id); assert.deepStrictEqual(msgs.map((m) => m.text), ['Hallo 😀', 'Hi Anna']);
    assert.strictEqual(fb.owner, 'Test Person'); assert.deepStrictEqual(fb.people.friends.map((p) => p.n), ['Jana Müller', 'Kai Lang']);
    const sec = await social.section(ex.find((e) => e.platform === 'fb').dir, 'connections/friends/your_friends.html'); assert.strictEqual(sec.total, 2);
    const r = await scanner.scan(root); const po = r.items.find((x) => x.rel.endsWith('555.jpg')), fp = r.items.find((x) => x.rel.endsWith('777.jpg'));
    assert.strictEqual(po.src, 'insta'); assert.strictEqual(po.d, '2023-06-18 19:45:00'); assert.strictEqual(po.lat, 47.9833); assert.strictEqual(po.lon, 9.11667);
    assert.strictEqual(fp.src, 'fb'); assert.strictEqual(fp.d, '2015-07-20 22:30:09');
  });
  await test('1.2.1: Bildgröße aus dem Dateikopf (ganze Bilder)', () => {
    const imgsize = require('../src/imgsize'); const d = path.join(__dirname, 'fixture_img');
    assert.deepStrictEqual(imgsize.sizeOf(path.join(d, 'quer_gedreht6.jpg')), { w: 60, h: 120 }); // EXIF-Drehung 90° → hoch
    assert.deepStrictEqual(imgsize.sizeOf(path.join(d, 'quer.png')), { w: 90, h: 40 });
    assert.deepStrictEqual(imgsize.sizeOf(path.join(d, 'hoch.webp')), { w: 50, h: 100 });
    assert.deepStrictEqual(imgsize.sizeOf(path.join(d, 'hoch.gif')), { w: 33, h: 77 });
    assert.deepStrictEqual(imgsize.sizeOf(path.join(__dirname, 'fixture', 'Snapchat', 'Fotos', '2020-01-31_8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg')), { w: 64, h: 80 });
    assert.strictEqual(imgsize.sizeOf(path.join(d, 'gibtsnicht.jpg')), null);
  });
  await test('1.3.0: Ordner-Abgleich – nur neue/geänderte Dateien lesen, gelöschte entfernen', async () => {
    const d = fs.mkdtempSync(path.join(os.tmpdir(), 'scsync-')); fs.cpSync(FIX, d, { recursive: true });
    const r1 = await scanner.scan(d); const n1 = r1.items.length; assert.ok(n1 >= 3);
    assert.ok(r1.items.every((x) => x.mt > 0), 'Änderungsdatum gespeichert');
    const r2 = await scanner.scan(d, () => {}, () => false, r1); assert.strictEqual(r2.unchanged, true);
    const src = r1.items.find((x) => x.t === 'p'); const f0 = path.join(d, ...src.rel.split('/'));
    fs.copyFileSync(f0, path.join(path.dirname(f0), 'IMG_20230615_101010.jpg'));
    const gone = r1.items.find((x) => x.id !== src.id); fs.renameSync(path.join(d, ...gone.rel.split('/')), path.join(d, 'weg.txt'));
    let reads = 0; const r3 = await scanner.scan(d, (p) => { if (p.phase === 'read') reads = p.total; }, () => false, r1);
    assert.strictEqual(r3.added.length, 1); assert.strictEqual(r3.removed.length, 1); assert.strictEqual(r3.removed[0], gone.id);
    assert.strictEqual(reads, 1, 'nur die neue Datei wird gelesen');
    assert.strictEqual(r3.items.length, n1); assert.ok(r3.items.find((x) => x.rel.endsWith('IMG_20230615_101010.jpg')));
    const old = r3.items.find((x) => x.id === src.id); assert.deepStrictEqual({ ...old, mt: 0 }, { ...src, mt: 0 }, 'übernommene Einträge unverändert');
    // alter Index ohne mt: gleiche Größe gilt als unverändert
    const legacy = { ...r3, items: r3.items.map(({ mt, ...x }) => x) }; const r4 = await scanner.scan(d, () => {}, () => false, legacy);
    assert.ok(!r4.unchanged || r4.items === legacy.items); assert.strictEqual((r4.added || []).length, 0);
    fs.rmSync(d, { recursive: true, force: true });
  });
  await test('1.3.0: Sortierung und Bereichsauswahl', () => {
    const it = [{ id: 'a', d: '2020-01-02 10:00:00', day: '2020-01-02', rel: 'x/b10.jpg', size: 5 }, { id: 'b', d: '2021-05-01 10:00:00', day: '2021-05-01', rel: 'x/b2.jpg', size: 50 }, { id: 'c', d: '2019-03-03 10:00:00', day: '2019-03-03', rel: 'x/a.jpg', size: 20 }];
    assert.deepStrictEqual(core.sortAndGroup(it, 'new').map(([d]) => d), ['2021-05-01', '2020-01-02', '2019-03-03']);
    assert.deepStrictEqual(core.sortAndGroup(it, 'old').map(([d]) => d), ['2019-03-03', '2020-01-02', '2021-05-01']);
    assert.deepStrictEqual(core.sortAndGroup(it, 'name')[0][1].map((x) => x.id), ['c', 'b', 'a']);
    assert.deepStrictEqual(core.sortAndGroup(it, 'size')[0][1].map((x) => x.id), ['b', 'c', 'a']);
    assert.deepStrictEqual(core.rangeIds(it, 'c', 'a'), ['a', 'b', 'c']);
    const pl = core.planSync(new Map([['p1', { size: 1, mt: 100 }], ['p2', { size: 2, mt: 100 }], ['p3', { size: 3 }]]), [{ rel: 'p1', size: 1, mt: 100 }, { rel: 'p2', size: 2, mt: 9000 }, { rel: 'p3', size: 3, mt: 5 }, { rel: 'p4', size: 4, mt: 1 }]);
    assert.deepStrictEqual([pl.keep.map((x) => x.rel), pl.todo.map((x) => x.rel), pl.gone], [['p1', 'p3'], ['p2', 'p4'], []]);
  });
  await test('1.4.0: alle 8 Sprachen vollständig (Schlüssel, Platzhalter)', () => {
    const keys = JSON.parse(fs.readFileSync(path.join(__dirname, '..', '..', 'shared', 'i18n', '_keys.json'), 'utf8'));
    const fs2 = path.join(__dirname, '..', 'renderer', 'lib', 'lang');
    for (const l of ['es', 'fr', 'it', 'nl', 'pl', 'pt']) {
      const win = {}; new Function('window', fs.readFileSync(path.join(fs2, l + '.js'), 'utf8'))(win); const tb = win.SC_I18N[l];
      for (const k of Object.keys(keys)) { assert.ok(tb[k], l + ' fehlt ' + k); assert.deepStrictEqual((k.match(/\{\d\}/g) || []).sort(), (tb[k].match(/\{\d\}/g) || []).sort(), l + ' Platzhalter ' + k); }
    }
  });
  await test('1.4.3: Privater Bereich – verschlüsselt, Original weg, spulbar, wiederherstellbar, PIN', async () => {
    const { Vault, ivAt, pinHash, pinOk } = require('../src/vault');
    const crypto = require('crypto'); const d = fs.mkdtempSync(path.join(require('os').tmpdir(), 'scv-'));
    const src = path.join(d, 'clip.mp4'); const data = crypto.randomBytes(300001); fs.writeFileSync(src, data);
    const v = new Vault(path.join(d, 'v'), crypto.randomBytes(32));
    const r = await v.add([{ id: 'a', src, name: 'clip.mp4', d: '2024-02-03 10:11:12', t: 'v' }, { id: 'b', src: path.join(d, 'fehlt.jpg') }]);
    assert.deepStrictEqual(r.moved, ['a']); assert.strictEqual(r.failed.length, 1); assert.ok(!fs.existsSync(src), 'Original gelöscht');
    const e = v.list()[0]; const raw = fs.readFileSync(path.join(d, 'v', e.file)); assert.ok(!raw.includes(data.subarray(1000, 1032)), 'nur verschlüsselt abgelegt');
    assert.ok(!fs.readFileSync(path.join(d, 'v', 'index.scv')).includes(Buffer.from('clip.mp4')), 'Index verschlüsselt');
    const part = await new Promise((res) => { const p = []; v.stream(e, 12345, 99999).on('data', (c) => p.push(c)).on('end', () => res(Buffer.concat(p))); });
    assert.ok(part.equals(data.subarray(12345, 100000)), 'Teilbereich (Spulen) stimmt');
    assert.strictEqual(ivAt(Buffer.from('00ffffffffffffffffffffffffffffff', 'hex'), 16).toString('hex'), '01000000000000000000000000000000');
    const back = await v.restore(e.id, path.join(d, 'zurueck')); assert.ok(fs.readFileSync(back).equals(data)); assert.strictEqual(v.list().length, 0);
    const pin = pinHash('2468'); assert.ok(pinOk('2468', pin)); assert.ok(!pinOk('1357', pin)); assert.ok(!JSON.stringify(pin).includes('2468'));
    fs.rmSync(d, { recursive: true, force: true });
  });
  await test('1.4.3: Video wischen spult (Zielzeit)', () => {
    const { logic } = require('../renderer/lib/vplayer.js');
    assert.strictEqual(logic.seekTarget(10, 60, 100, 1000), 16); assert.strictEqual(logic.seekTarget(10, 60, -1000, 1000), 0); assert.strictEqual(logic.seekTarget(500, 3600, 1000, 1000), 1100); assert.strictEqual(logic.seekTarget(50, 60, 1000, 1000), 60);
  });
  await test('1.5.0: Teilen-Quest (XP, Tageslimit, Serie, Erfolge, Testzeit, Hinweis)', () => {
    const Q = require('../renderer/lib/quest.js');
    const T0 = Date.UTC(2026, 11, 18, 12), D = 86400000, d0 = Q.dayOf(T0, 0);
    const s = Q.blank();
    let r = Q.act(s, 'share', 'wa', [], T0, d0);
    assert.strictEqual(r.xp, 20); assert.deepStrictEqual(r.newAch, ['first_share']); assert.strictEqual(r.trialH, 24); assert.strictEqual(s.trialUntil, T0 + 24 * 3600000);
    r = Q.act(s, 'story', 'ig_story', ['storycard'], T0, d0); assert.strictEqual(r.xp, 30); assert.ok(r.newAch.includes('first_story') && r.newAch.includes('story_card'));
    r = Q.act(s, 'share', 'wa_status', ['ms'], T0, d0); assert.ok(r.newAch.includes('three_platforms') && r.newAch.includes('wa_status') && r.newAch.includes('pc_shared'));
    Q.act(s, 'invite', 'more', [], T0, d0); r = Q.act(s, 'card', 'feed', [], T0, d0); assert.strictEqual(r.rankUp, 1); assert.strictEqual(s.shares, 4);
    assert.strictEqual(s.xp, 20 + 30 + 20 + 25 + 10); assert.strictEqual(s.dayCount, 5);
    r = Q.act(s, 'share', 'tg', [], T0, d0); assert.strictEqual(r.counted, false); assert.strictEqual(r.xp, 0); assert.strictEqual(s.xp, 105);
    r = Q.act(s, 'share', 'tg', [], T0 + D, d0 + 1); assert.strictEqual(r.xp, 30); assert.strictEqual(s.streak, 2); assert.strictEqual(Q.rankIndex(s.xp), 1); assert.strictEqual(r.rankUp, null);
    r = Q.act(s, 'share', 'tg', [], T0 + 3 * D, d0 + 3); assert.strictEqual(r.xp, 20); assert.strictEqual(s.streak, 1);
    const c = Q.blank(); assert.strictEqual(Q.grantTrial(c, 300, T0), 300); assert.strictEqual(Q.grantTrial(c, 168, T0), 36); assert.strictEqual(Q.grantTrial(c, 24, T0), 0);
    assert.strictEqual(Q.grantTrial(c, 24, Date.UTC(2027, 0, 5, 12)), 24);
    assert.strictEqual(Q.rankIndex(2999), 4); assert.strictEqual(Q.rankIndex(3000), 5); assert.ok(Q.styleUnlocked('gold', 100) && !Q.styleUnlocked('neon', 699));
    const h = Q.blank(); assert.ok(Q.hintDue(h, T0, d0)); Q.hintShown(h, T0, d0); assert.ok(!Q.hintDue(h, T0, d0)); assert.ok(Q.hintDue(h, T0 + D, d0 + 1));
    Q.hintDismissed(h, T0); Q.hintDismissed(h, T0); Q.hintDismissed(h, T0); assert.ok(!Q.hintDue(h, T0 + 2 * D, d0 + 2)); assert.ok(Q.hintDue(h, T0 + 8 * D, d0 + 8));
  });
  await test('1.5.0: Was kann Snap Chronik? (Speicher, An diesem Tag, Tipps)', () => {
    const G = require('../renderer/lib/guide.js');
    const m = (id, d, size, v) => ({ id, d, size, t: v ? 'v' : 'p' });
    const l = [m('a', '2024-12-18T10:00:00', 3000000), m('b', '2023-12-18T09:00:00', 50000000, true), m('c', '2026-12-18T08:00:00', 1000000), m('d', '2025-06-01T08:00:00', 0)];
    const s = G.storage(l);
    assert.strictEqual(s.total, 54000000); assert.strictEqual(s.videos, 50000000); assert.strictEqual(s.nPhotos, 3); assert.strictEqual(s.nVideos, 1);
    assert.deepStrictEqual(s.largest.map((x) => x.id), ['b', 'a', 'c']); assert.strictEqual(s.byYear[0][0], '2026');
    assert.deepStrictEqual(G.onThisDay(l, '2026-12-18').map((x) => x.id), ['a', 'b']);
    assert.strictEqual(G.fmtSize(1234567890), '1,2 GB'); assert.strictEqual(G.fmtSize(340000000), '340 MB'); assert.strictEqual(G.fmtSize(3000000), '3,0 MB');
    assert.strictEqual(G.tipFor('cal', [])[0], 'cal');
  });
  await test('1.5.0: Tipps und Fortschritt', () => {
    const G = require('../renderer/lib/guide.js');
    assert.strictEqual(G.tipFor('cal', ['tip_cal']), null); assert.strictEqual(G.tipFor('social', []), null);
    assert.strictEqual(G.ENTRIES.length, 16); assert.strictEqual(G.tried(['used_feed', 'used_cal', 'tip_map']), 3);
  });
  fs.rmSync(tmp, { recursive: true, force: true });
  console.log(`\n${pass} bestanden, ${fail} fehlgeschlagen, ${skipped} übersprungen`);
  process.exit(fail ? 1 : 0);
})();
