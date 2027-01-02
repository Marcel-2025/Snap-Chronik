// Snap Chronik – Electron-Hauptprozess
const { app, BrowserWindow, ipcMain, dialog, shell, protocol, nativeTheme, nativeImage, clipboard, desktopCapturer, screen, safeStorage } = require('electron');
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const { Readable } = require('stream');
const scanner = require('./src/scanner');
const tools = require('./src/tools');
const store = require('./src/store');
const phone = require('./src/phone');
const core = require('./src/core');
const social = require('./src/social');
const imgsize = require('./src/imgsize');
const development = require('./src/development');
const library = require('./src/library');
const vaultLib = require('./src/vault');
const TEST_BUILD = development.isTestBuild(require('./package.json'));

const PORTABLE = !!process.env.PORTABLE_EXECUTABLE_DIR;
if (PORTABLE) app.setPath('userData', path.join(process.env.PORTABLE_EXECUTABLE_DIR, 'SnapChronik_Daten'));
const DATA = () => app.getPath('userData');
const RENDERER = path.join(__dirname, 'renderer');

protocol.registerSchemesAsPrivileged([{ scheme: 'sc', privileges: { standard: true, secure: true, supportFetchAPI: true, stream: true, bypassCSP: true } }]);

// ---------- Ablage ----------
const readJson = (f, d) => { try { return JSON.parse(fs.readFileSync(f, 'utf8')); } catch { return d; } };
const writeJson = (f, v) => { fs.mkdirSync(path.dirname(f), { recursive: true }); const tmp = f + '.tmp'; fs.writeFileSync(tmp, JSON.stringify(v)); fs.renameSync(tmp, f); };
const libsFile = () => path.join(DATA(), 'libraries.json');
const settingsFile = () => path.join(DATA(), 'settings.json');
const indexFile = (id) => path.join(DATA(), 'libraries', id, 'index.json');
const favFile = (id) => path.join(DATA(), 'libraries', id, 'favorites.json');
const albumFile = (id) => path.join(DATA(), 'libraries', id, 'albums.json');
// 1.2.1: neuer Ordner „thumbs2“ – alle Vorschaubilder zeigen das ganze Bild (alte Windows-Vorschauen waren teils quadratische Ausschnitte)
const thumbDir = (id) => path.join(DATA(), 'libraries', id, 'thumbs2');
const ratioFile = (id) => path.join(DATA(), 'libraries', id, 'ratios.json');
const ratioCache = new Map(); const ratioTimers = new Map();
function ratios(id) { if (!ratioCache.has(id)) ratioCache.set(id, readJson(ratioFile(id), {})); return ratioCache.get(id); }
function putRatio(id, itemId, w, h) {
  if (!(w > 0 && h > 0)) return; const r = Math.round((w / h) * 1000) / 1000; const m = ratios(id); if (m[itemId] === r) return; m[itemId] = r;
  clearTimeout(ratioTimers.get(id)); ratioTimers.set(id, setTimeout(() => { try { writeJson(ratioFile(id), m); } catch { /* später */ } }, 1500));
}
const libs = () => readJson(libsFile(), []);
const libById = (id) => libs().find((l) => l.id === id);
const indexCache = new Map();
function getIndex(id) {
  if (!indexCache.has(id)) indexCache.set(id, readJson(indexFile(id), null));
  return indexCache.get(id);
}
let ownedCache = [];
const devOwned = () => development.premiumDevOwned(app, process.env, { testBuild: TEST_BUILD, devPro: TEST_BUILD && readJson(settingsFile(), {}).devPro === true });
// 1.5.0: Premium-Testzeit aus der Teilen-Quest (lokal in den Einstellungen, läuft ab)
const trialOwned = () => { const q = readJson(settingsFile(), {}).quest; return q && q.trialUntil > Date.now() ? ['mc_lifetime'] : []; };
const ent = () => core.entitlements(ownedCache.concat(devOwned(), trialOwned()));

// ---------- Fenster ----------
let win;
function createWindow() {
  const s = readJson(settingsFile(), {});
  win = new BrowserWindow({
    width: s.w || 1360, height: s.h || 880, minWidth: 380, minHeight: 560, backgroundColor: '#0F0F10', title: 'Snap Chronik',
    icon: path.join(__dirname, 'build', 'icon.png'), autoHideMenuBar: true, show: false,
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  win.on('close', () => { const b = win.getBounds(); const cur = readJson(settingsFile(), {}); writeJson(settingsFile(), { ...cur, w: b.width, h: b.height }); });
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https?:/.test(url)) shell.openExternal(url); return { action: 'deny' }; });
  // 1.4.2 (§8): Aufnahme ohne Auswahl-Dialog – App-Fenster oder ganzer Bildschirm
  win.webContents.session.setDisplayMediaRequestHandler((req, cb) => {
    desktopCapturer.getSources({ types: ['window', 'screen'] }).then((srcs) => {
      const disp = screen.getDisplayMatching(win.getBounds());
      const scr = srcs.filter((x) => x.id.startsWith('screen:'));
      const onScreen = scr.find((x) => String(x.display_id) === String(disp.id)) || scr[0];
      // App-Fenster; findet das System das Fenster nicht (z. B. ohne Fenstermanager), dann der Bildschirm
      const src = capture.recMode === 'screen' ? onScreen : (srcs.find((x) => x.id === win.getMediaSourceId()) || srcs.find((x) => x.name === win.getTitle() && x.id.startsWith('window:')) || onScreen);
      cb(src ? { video: src } : {});
    }).catch(() => cb({}));
  }, { useSystemPicker: false });
  win.loadFile(path.join(RENDERER, 'index.html'));
}

// sc://media/<lib>/<rel>, sc://thumb/<lib>/<id>.jpg – mit Range (Videos spulbar)
function serveFile(file, req) {
  return fsp.stat(file).then((st) => {
    const type = phone.TYPES[path.extname(file).toLowerCase()] || 'application/octet-stream';
    const r = (req.headers.get('range') || '').match(/bytes=(\d*)-(\d*)/);
    let start = 0, end = st.size - 1, status = 200;
    const headers = { 'Content-Type': type, 'Accept-Ranges': 'bytes' };
    if (r) { if (r[1] !== '') { start = +r[1]; if (r[2] !== '') end = Math.min(+r[2], st.size - 1); } else if (r[2] !== '') start = Math.max(0, st.size - +r[2]); status = 206; headers['Content-Range'] = `bytes ${start}-${end}/${st.size}`; }
    headers['Content-Length'] = String(end - start + 1);
    return new Response(Readable.toWeb(fs.createReadStream(file, { start, end })), { status, headers });
  }).catch(() => new Response('404', { status: 404 }));
}
// ---------- 1.4.3: Privater Bereich ----------
// Schlüssel je PC, mit Windows DPAPI (safeStorage) geschützt; Dateien liegen verschlüsselt in <Daten>\privat.
let vaultInst = null;
function vault() {
  if (vaultInst) return vaultInst;
  const dir = path.join(DATA(), 'privat'); fs.mkdirSync(dir, { recursive: true });
  const kf = path.join(dir, 'key.bin'); let key = null;
  const canProtect = (() => { try { return safeStorage.isEncryptionAvailable(); } catch { return false; } })();
  try {
    const raw = fs.readFileSync(kf);
    if (raw.subarray(0, 4).toString() === 'DPA1') key = Buffer.from(safeStorage.decryptString(raw.subarray(4)), 'hex');
    else if (raw.subarray(0, 4).toString() === 'RAW1') key = Buffer.from(raw.subarray(4).toString(), 'hex');
  } catch { /* neu */ }
  if (!key || key.length !== 32) {
    key = require('crypto').randomBytes(32);
    fs.writeFileSync(kf, canProtect ? Buffer.concat([Buffer.from('DPA1'), safeStorage.encryptString(key.toString('hex'))]) : Buffer.from('RAW1' + key.toString('hex')));
  }
  vaultInst = new vaultLib.Vault(dir, key); return vaultInst;
}
const pinFile = () => path.join(DATA(), 'privat', 'pin.json');
const vaultUnlocked = { on: false };

function registerProtocol() {
  protocol.handle('sc', (req) => {
    const u = new URL(req.url);
    const parts = u.pathname.split('/').filter(Boolean).map(decodeURIComponent);
    // 1.4.2: sc://shots/<datei> – eigene Screenshots/Aufnahmen für die Teilen-Ansicht
    if (u.hostname === 'shots') {
      const f = capture.resolve(parts.join('/')); if (!f) return new Response('403', { status: 403 });
      return serveFile(f, req).then((r) => { const h = new Headers(r.headers); h.set('Access-Control-Allow-Origin', '*'); return new Response(r.body, { status: r.status, headers: h }); });
    }
    // 1.4.3: sc://vault/<id> – Datei aus dem privaten Bereich, beim Lesen entschlüsselt (mit Range, damit Videos spulbar sind)
    if (u.hostname === 'vault') {
      if (!vaultUnlocked.on) return new Response('403', { status: 403 });
      const e = vault().list().find((x) => x.id === parts[0]); if (!e) return new Response('404', { status: 404 });
      const size = vault().plainSize(e); const type = phone.TYPES[path.extname(e.name).toLowerCase()] || 'application/octet-stream';
      const r = (req.headers.get('range') || '').match(/bytes=(\d*)-(\d*)/);
      let start = 0, end = size - 1, status = 200; const headers = { 'Content-Type': type, 'Accept-Ranges': 'bytes', 'Cache-Control': 'no-store' };
      if (r) { if (r[1] !== '') { start = +r[1]; if (r[2] !== '') end = Math.min(+r[2], size - 1); } else if (r[2] !== '') start = Math.max(0, size - +r[2]); status = 206; headers['Content-Range'] = `bytes ${start}-${end}/${size}`; }
      headers['Content-Length'] = String(Math.max(0, end - start + 1));
      if (size <= 0) return new Response(new Uint8Array(0), { status: 200, headers });
      return new Response(Readable.toWeb(vault().stream(e, start, end)), { status, headers });
    }
    const lib = libById(parts[0]);
    if (!lib) return new Response('404', { status: 404 });
    // 1.4.1: sc://quick/<lib>/<rel> – Sofort-Vorschau aus dem EXIF der Datei (nur Dateianfang lesen)
    if (u.hostname === 'quick') {
      const f = path.normalize(path.join(lib.root, ...parts.slice(1)));
      if (!f.startsWith(path.normalize(lib.root) + path.sep)) return new Response('403', { status: 403 });
      const jp = imgsize.exifThumb(f);
      return jp ? new Response(jp, { headers: { 'Content-Type': 'image/jpeg', 'Cache-Control': 'max-age=3600' } }) : new Response('404', { status: 404 });
    }
    const base = u.hostname === 'thumb' ? thumbDir(lib.id) : lib.root;
    const f = path.normalize(path.join(base, ...parts.slice(1)));
    if (!f.startsWith(path.normalize(base) + path.sep)) return new Response('403', { status: 403 });
    return serveFile(f, req);
  });
}

// ---------- 1.4.2 (§8): Screenshot, Aufnahme, Teilen, Screenshots-Ordner ----------
// Ablage: Bilder\Flondy\Snap Chronik (Screenshots + Aufnahmen); Teilen-Karten ebenda unter „Teilen“.
const capture = {
  recMode: 'window',
  root() { return path.join(app.getPath('pictures'), 'Flondy', 'Snap Chronik'); },
  stamp() { const d = new Date(), z = (n) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}_${z(d.getHours())}-${z(d.getMinutes())}-${z(d.getSeconds())}`; },
  resolve(rel) { const root = path.normalize(this.root()); const f = path.normalize(path.join(root, ...String(rel).split('/'))); return f.startsWith(root + path.sep) ? f : null; },
  async list() {
    const out = []; const root = this.root();
    for (const sub of ['Screenshots', 'Aufnahmen', 'Teilen']) {
      let names = []; try { names = await fsp.readdir(path.join(root, sub)); } catch { continue; }
      for (const n of names) {
        if (!/\.(png|jpe?g|mp4|webm)$/i.test(n)) continue;
        try { const st = await fsp.stat(path.join(root, sub, n)); out.push({ rel: sub + '/' + n, name: n, kind: sub, video: /\.(mp4|webm)$/i.test(n), size: st.size, t: st.mtimeMs }); } catch { /* */ }
      }
    }
    return out.sort((a, b) => b.t - a.t);
  },
};
// ---------- IPC ----------
const jobs = { stop: false };
function handle(name, fn) { ipcMain.handle(name, async (_e, ...a) => { try { return await fn(...a); } catch (e) { return { error: String(e && e.message || e) }; } }); }

handle('app:info', () => ({ os: require('os').release(), arch: process.arch, country: (() => { try { return app.getLocaleCountryCode() || ''; } catch { return ''; } })(), locale: app.getLocale(), version: app.getVersion(), portable: PORTABLE, store: store.STORE, platform: process.platform, systemDark: nativeTheme.shouldUseDarkColors, dev: devOwned().length > 0, testBuild: TEST_BUILD }));
handle('settings:get', () => readJson(settingsFile(), {}));
handle('settings:set', (patch) => { const s = { ...readJson(settingsFile(), {}), ...patch }; writeJson(settingsFile(), s); return s; });
handle('skins:get', () => readJson(path.join(RENDERER, 'shared', 'skins.json'), { skins: [] }));
handle('cities:get', () => readJson(path.join(RENDERER, 'shared', 'cities.json'), []));

handle('libs:list', () => libs());
handle('libs:pick', async () => { const r = await dialog.showOpenDialog(win, { title: 'Ordner mit Fotos wählen', properties: ['openDirectory'] }); return r.canceled ? null : r.filePaths[0]; });
handle('libs:add', async (root, name) => {
  const all = libs();
  if (all.length >= core.FREE_LIBRARIES && !ent().premium && !all.some((l) => l.root === root)) return { error: 'premium', feature: 'libraries' };
  let lib = all.find((l) => l.root === root);
  if (!lib) { lib = { id: Date.now().toString(36), name: name || path.basename(root), root, created: new Date().toISOString() }; all.push(lib); writeJson(libsFile(), all); }
  return lib;
});
handle('libs:rename', (id, name) => { const all = libs(); const l = all.find((x) => x.id === id); if (l) { l.name = name; writeJson(libsFile(), all); } return all; });
handle('libs:change', async (id) => {
  const root = await dialog.showOpenDialog(win, { title: 'Ordner für diese Bibliothek wählen', properties: ['openDirectory'] }).then((r) => r.canceled ? null : r.filePaths[0]);
  if (!root) return null;
  const all = libs();
  const changed = library.changeLibrary(all, id, root);
  if (!changed) return null;
  const next = all.map((l) => l.id === id ? changed : l);
  writeJson(libsFile(), next);
  if (sync.watchId === id) unwatch();
  indexCache.delete(id);
  fs.rmSync(path.join(DATA(), 'libraries', id), { recursive: true, force: true });
  win.webContents.send('lib:changed', { id, changed: true, rootChanged: true });
  return changed;
});
handle('libs:remove', (id) => { if (sync.watchId === id) unwatch(); const all = libs().filter((x) => x.id !== id); writeJson(libsFile(), all); indexCache.delete(id); fs.rmSync(path.join(DATA(), 'libraries', id), { recursive: true, force: true }); return all; });
handle('libs:scan', async (id) => {
  const lib = libById(id); if (!lib) return { error: 'Bibliothek nicht gefunden' };
  jobs.stop = false; jobs.running = true;
  let res; try { res = await scanner.scan(lib.root, (p) => win && win.webContents.send('progress', { job: 'scan', ...p }), () => jobs.stop); } finally { jobs.running = false; }
  if (jobs.stop) return { stopped: true };
  const idx = { id, root: lib.root, scannedAt: new Date().toISOString(), ...res };
  writeJson(indexFile(id), idx); indexCache.set(id, idx);
  const all = libs(); const l = all.find((x) => x.id === id); if (l) { l.count = res.items.length; l.scannedAt = idx.scannedAt; l.snap = !!res.snap; writeJson(libsFile(), all); }
  return { ok: true, stats: res.stats };
});
// 1.3.0: Ordner laufend abgleichen – wie eine Galerie: neue, geänderte und gelöschte Dateien werden ohne „Neu einlesen“ erkannt
const sync = { busy: false, again: false, watch: null, watchId: null, timer: null, poll: null };
async function syncLib(id) {
  const lib = libById(id); const prev = getIndex(id); if (!lib || !prev || !Array.isArray(prev.items)) return { unchanged: true };
  if (jobs.running) return { busy: true };
  if (sync.busy) { sync.again = true; return { busy: true }; }
  sync.busy = true;
  try {
    if (!fs.existsSync(lib.root)) return { unchanged: true, missing: true };
    const res = await scanner.scan(lib.root, () => {}, () => false, prev);
    if (res.unchanged) return { unchanged: true };
    const idx = { ...prev, scannedAt: new Date().toISOString(), items: res.items, snap: res.snap, stats: res.stats };
    writeJson(indexFile(id), idx); indexCache.set(id, idx);
    const all = libs(); const l = all.find((x) => x.id === id); if (l) { l.count = res.items.length; l.scannedAt = idx.scannedAt; writeJson(libsFile(), all); }
    const out = { id, added: res.added, removed: res.removed, changed: res.changed };
    if (win && !win.isDestroyed()) win.webContents.send('lib:changed', out);
    return out;
  } finally {
    sync.busy = false;
    if (sync.again) { sync.again = false; setTimeout(() => syncLib(id), 400); }
  }
}
function unwatch() { if (sync.watch) { try { sync.watch.close(); } catch { /* */ } } sync.watch = null; clearTimeout(sync.timer); clearInterval(sync.poll); sync.poll = null; sync.watchId = null; }
function watchLib(id) {
  unwatch(); const lib = libById(id); if (!lib || readJson(settingsFile(), {}).autoSync === false) return false;
  sync.watchId = id;
  const kick = (_ev, name) => {
    // nur Medien und Ordner zählen (keine .tmp/.json-Schreibvorgänge anderer Programme)
    if (name && /\.(tmp|crdownload|part|ini|db|json|html)$/i.test(String(name))) return;
    clearTimeout(sync.timer); sync.timer = setTimeout(() => syncLib(id), 1500);
  };
  try { sync.watch = fs.watch(lib.root, { recursive: true }, kick); sync.watch.on('error', () => { unwatch(); sync.watchId = id; sync.poll = setInterval(() => syncLib(id), 30000); }); }
  catch { sync.poll = setInterval(() => syncLib(id), 30000); }
  // Sicherheitsnetz (z. B. Netzlaufwerke, USB-Sticks ohne Änderungsmeldungen)
  if (!sync.poll) sync.poll = setInterval(() => syncLib(id), 120000);
  return true;
}
handle('libs:sync', (id) => syncLib(id));
// 1.3.0: Screenshot aus einem Video → Bilder\Snap Chronik
// 1.4.3: Privater Bereich
handle('vault:state', () => ({ pin: fs.existsSync(pinFile()), unlocked: vaultUnlocked.on, count: vault().list().length, protected: (() => { try { return safeStorage.isEncryptionAvailable(); } catch { return false; } })() }));
handle('vault:unlock', (pin) => { const rec = readJson(pinFile(), null); if (rec && !vaultLib.pinOk(pin, rec)) return { ok: false }; vaultUnlocked.on = true; return { ok: true }; });
handle('vault:lock', () => { vaultUnlocked.on = false; return true; });
handle('vault:setPin', (pin) => { if (!vaultUnlocked.on) return { ok: false }; if (pin) writeJson(pinFile(), vaultLib.pinHash(pin)); else { try { fs.unlinkSync(pinFile()); } catch { /* */ } } return { ok: true }; });
handle('vault:list', () => (vaultUnlocked.on ? vault().list().map(({ id, name, d, t, lat, lon, size, added }) => ({ id, name, d, t, lat, lon, size, added })) : []));
handle('vault:add', async (libId, ids) => {
  const lib = libById(libId); const idx = getIndex(libId); if (!lib || !idx) return { moved: [], failed: [] };
  const want = new Set(ids); const items = idx.items.filter((m) => want.has(m.id)).map((m) => ({ id: m.id, src: path.join(lib.root, ...m.rel.split('/')), name: path.basename(m.rel), d: m.d, t: m.t, lat: m.lat, lon: m.lon }));
  const res = await vault().add(items);
  // Vorschaubilder der verschobenen Dateien gleich mit entfernen, Index sofort bereinigen
  for (const id of res.moved) { try { fs.unlinkSync(path.join(thumbDir(libId), id + '.jpg')); } catch { /* */ } }
  if (res.moved.length) {
    const gone = new Set(res.moved); const cur = getIndex(libId); const next = { ...cur, items: cur.items.filter((m) => !gone.has(m.id)) };
    writeJson(indexFile(libId), next); indexCache.set(libId, next);
    const fv = readJson(favFile(libId), []); if (Array.isArray(fv) && fv.some((x) => gone.has(x))) writeJson(favFile(libId), fv.filter((x) => !gone.has(x)));
    const all = libs(); const l = all.find((x) => x.id === libId); if (l) { l.count = next.items.length; writeJson(libsFile(), all); }
  }
  return res;
});
handle('vault:restore', async (id) => { if (!vaultUnlocked.on) return null; return vault().restore(id, path.join(app.getPath('pictures'), 'Snap Chronik')); });
handle('vault:remove', async (id) => { if (!vaultUnlocked.on) return false; await vault().remove(id); return true; });

handle('shot:save', async (name, dataUrl) => {
  const m = String(dataUrl).match(/^data:image\/png;base64,(.+)$/); if (!m) return { error: 'format' };
  const dir = path.join(app.getPath('pictures'), 'Snap Chronik'); await fsp.mkdir(dir, { recursive: true });
  const f = path.join(dir, String(name).replace(/[^\w.-]/g, '_')); await fsp.writeFile(f, Buffer.from(m[1], 'base64')); return { path: f };
});
handle('libs:watch', (id) => (id ? watchLib(id) : (unwatch(), false)));
handle('albums:get', (id) => readJson(albumFile(id), []));
handle('albums:set', (id, list) => { writeJson(albumFile(id), list); return list; });
handle('job:stop', () => { jobs.stop = true; return true; });
handle('index:get', (id) => getIndex(id));
handle('favs:get', (id) => readJson(favFile(id), []));
handle('favs:set', (id, list) => { writeJson(favFile(id), list); return list; });
handle('thumb:save', async (id, itemId, dataUrl) => {
  const m = String(dataUrl).match(/^data:image\/jpeg;base64,(.+)$/); if (!m) return false;
  const buf = Buffer.from(m[1], 'base64');
  const f = path.join(thumbDir(id), itemId + '.jpg'); await fsp.mkdir(path.dirname(f), { recursive: true }); await fsp.writeFile(f, buf);
  try { const sz = nativeImage.createFromBuffer(buf).getSize(); putRatio(id, itemId, sz.width, sz.height); } catch { /* egal */ }
  return true;
});
handle('ratios:get', (id) => ratios(id));
// 1.2.0: Vorschaubilder vorab erzeugen und behalten – fehlende Ids liefern, Windows-Systemvorschau (auch für Videos) nutzen
handle('thumb:missing', async (id) => {
  const idx = await getIndex(id); if (!idx) return [];
  let have = new Set(); try { have = new Set((await fsp.readdir(thumbDir(id))).map((f) => f.slice(0, -4))); } catch { /* noch keine */ }
  return idx.items.filter((m) => !have.has(m.id)).map((m) => m.id);
});
handle('thumb:native', async (id, ids) => {
  const l = libById(id); const idx = await getIndex(id); if (!l || !idx) return { ok: [], fail: ids };
  const by = new Map(idx.items.map((m) => [m.id, m])); const ok = [], fail = [];
  await fsp.mkdir(thumbDir(id), { recursive: true });
  // 1.4.1: 4 Vorschaubilder gleichzeitig statt nacheinander
  let k = 0;
  await Promise.all([0, 1, 2, 3].map(async () => { while (k < ids.length) { const iid = ids[k++];
    const m = by.get(iid); if (!m) continue;
    try {
      if (process.platform !== 'win32' && process.platform !== 'darwin') throw new Error('nicht unterstützt');
      const file = path.join(l.root, ...m.rel.split('/'));
      const img = await nativeImage.createThumbnailFromPath(file, { width: 400, height: 400 });
      if (img.isEmpty()) throw new Error('leer');
      // 1.2.1: Nur übernehmen, wenn das Systemvorschaubild das ganze Bild zeigt (gleiches Seitenverhältnis wie das Original).
      // Quadratische oder abweichende Vorschauen (Ausschnitt oder Ränder) erzeugt das Fenster selbst neu.
      const sz = img.getSize(); const tr = sz.width / sz.height;
      const orig = m.t === 'p' ? imgsize.sizeOf(file) : null;
      if (orig) { if (Math.abs(tr - orig.w / orig.h) > 0.03 * Math.max(tr, orig.w / orig.h)) throw new Error('Ausschnitt'); }
      else if (Math.abs(sz.width - sz.height) <= 2) throw new Error('quadratisch');
      await fsp.writeFile(path.join(thumbDir(id), iid + '.jpg'), img.toJPEG(82)); putRatio(id, iid, sz.width, sz.height); ok.push(iid);
    } catch { fail.push(iid); }
  } }));
  return { ok, fail };
});
// 1.6.0: Papierkorb leeren – die Dateien kommen in den Windows Papierkorb (dort noch wiederherstellbar) und aus dem Index
handle('trash:delete', async (id, ids) => {
  const l = libById(id); const idx = getIndex(id); const want = new Set(Array.isArray(ids) ? ids : []);
  if (!l || !idx || !want.size) return { ok: [], fail: [...want] };
  const root = path.resolve(l.root); const ok = []; const fail = [];
  for (const it of idx.items) {
    if (!want.has(it.id)) continue; want.delete(it.id);
    const f = path.resolve(root, ...String(it.rel || '').split('/'));
    if (!it.rel || !f.startsWith(root + path.sep)) { fail.push(it.id); continue; }
    try { if (fs.existsSync(f)) await shell.trashItem(f); ok.push(it.id); } catch { fail.push(it.id); }
  }
  fail.push(...want);
  if (ok.length) { const gone = new Set(ok); const next = { ...idx, items: idx.items.filter((x) => !gone.has(x.id)) }; writeJson(indexFile(id), next); indexCache.set(id, next); }
  return { ok, fail };
});
handle('file:show', (id, rel) => { const l = libById(id); if (l) shell.showItemInFolder(path.join(l.root, ...rel.split('/'))); return true; });
handle('file:open', (id, rel) => { const l = libById(id); if (l) shell.openPath(path.join(l.root, ...rel.split('/'))); return true; });
handle('cap:shot', async () => {
  if (!win) return { ok: false, error: 'Kein Fenster' };
  const img = await win.webContents.capturePage();
  const dir = path.join(capture.root(), 'Screenshots'); await fsp.mkdir(dir, { recursive: true });
  const file = path.join(dir, `SnapChronik_${capture.stamp()}.png`);
  await fsp.writeFile(file, img.toPNG());
  try { clipboard.writeImage(img); } catch { /* */ }
  return { ok: true, file, rel: 'Screenshots/' + path.basename(file) };
});
handle('cap:recMode', (m) => { capture.recMode = m === 'screen' ? 'screen' : 'window'; return true; });
handle('cap:recSave', async (buf, ext) => {
  const dir = path.join(capture.root(), 'Aufnahmen'); await fsp.mkdir(dir, { recursive: true });
  const file = path.join(dir, `SnapChronik_Aufnahme_${capture.stamp()}.${ext === 'mp4' ? 'mp4' : 'webm'}`);
  await fsp.writeFile(file, Buffer.from(buf));
  return { ok: true, file, rel: 'Aufnahmen/' + path.basename(file) };
});
handle('cap:saveCard', async (dataUrl) => {
  const m = /^data:image\/png;base64,(.+)$/.exec(String(dataUrl || '')); if (!m) return { ok: false };
  const dir = path.join(capture.root(), 'Teilen'); await fsp.mkdir(dir, { recursive: true });
  const file = path.join(dir, `SnapChronik_Teilen_${capture.stamp()}.png`);
  const buf = Buffer.from(m[1], 'base64'); await fsp.writeFile(file, buf);
  try { clipboard.writeImage(nativeImage.createFromBuffer(buf)); } catch { /* */ }
  return { ok: true, file, rel: 'Teilen/' + path.basename(file) };
});
handle('cap:list', () => capture.list());
handle('cap:openDir', async () => { const dir = capture.root(); await fsp.mkdir(dir, { recursive: true }); const e = await shell.openPath(dir); return { ok: !e, error: e || undefined }; });
handle('cap:show', (rel) => { const f = capture.resolve(rel); if (f) shell.showItemInFolder(f); return !!f; });
// 1.5.0 (§13): fertige Werbung aus der Flondy-Werbe-Bibliothek speichern (nur https://flondy.github.io/app-store/werbung/…) bzw. eingebaute Auswahl kopieren
const ADS_BASE = 'https://flondy.github.io/app-store/werbung/';
handle('ads:save', async (list) => {
  const dir = path.join(capture.root(), 'Werbung'); await fsp.mkdir(dir, { recursive: true }); const out = [];
  for (const src of (Array.isArray(list) ? list : []).slice(0, 20)) {
    try {
      const name = String(src).split('/').pop().replace(/[^A-Za-z0-9._-]/g, '_'); const f = path.join(dir, name);
      if (/^https:\/\//.test(src)) {
        if (!String(src).startsWith(ADS_BASE)) continue;
        const r = await require('electron').net.fetch(src); if (!r.ok) continue; await fsp.writeFile(f, Buffer.from(await r.arrayBuffer()));
      } else if (/^werbung\/[a-z_0-9]+\.jpg$/.test(src)) await fsp.copyFile(path.join(__dirname, 'renderer', src), f);
      else continue;
      out.push('Werbung/' + name);
    } catch { /* nächste Datei */ }
  }
  return out;
});
handle('cap:copyImage', (rel) => { const f = capture.resolve(rel); if (!f || !/\.(png|jpe?g)$/i.test(f)) return false; try { clipboard.writeImage(nativeImage.createFromPath(f)); return true; } catch { return false; } });
handle('cap:copyText', (t) => { clipboard.writeText(String(t || '').slice(0, 4000)); return true; });
// Werbe-Format: Fenster-Inhalt auf 9:16 bzw. 4:5 setzen (passt in den Bildschirm), 'normal' stellt die alte Größe wieder her
let fmtPrev = null;
handle('cap:format', (f) => {
  if (!win) return false;
  if (f === 'normal') { if (fmtPrev) { win.setContentSize(fmtPrev[0], fmtPrev[1]); fmtPrev = null; } return true; }
  const [cw, ch] = win.getContentSize(); if (!fmtPrev) fmtPrev = [cw, ch];
  if (win.isMaximized()) win.unmaximize();
  const wa = screen.getDisplayMatching(win.getBounds()).workAreaSize; const r = f === '4:5' ? 4 / 5 : 9 / 16;
  const h = Math.min(wa.height - 60, 1600); const w = Math.round(h * r);
  win.setContentSize(Math.max(380, w), h); win.center(); return true;
});
handle('link:open', (url) => { if (/^https?:\/\//.test(url) || /^ms-windows-store:/.test(url) || /^mailto:(flondy\.dev@gmail\.com)?\?/.test(url) || /^tg:\/\//.test(url)) shell.openExternal(url); return true; });
handle('clip:write', (txt) => { require('electron').clipboard.writeText(String(txt)); return true; });

// Snapchat-Daten (Chats, Freunde, Konto …) aus dem Export
handle('snap:data', (id) => snapData(id));
function snapData(id) {
  const lib = libById(id); const idx = getIndex(id);
  if (!lib || !idx || !idx.snap) return null;
  const dir = path.join(lib.root, ...idx.snap.dataDir.split('/').filter(Boolean));
  const r = (n) => readJson(path.join(dir, n), null);
  return { account: r('account.json'), accountHistory: r('account_history.json'), chats: r('chat_history.json'), friends: r('friends.json'), profile: r('user_profile.json'), ranking: r('ranking.json'), locations: r('location_history.json'), stories: r('story_history.json'), snaps: r('snap_history.json') };
}

// 1.2.0: Instagram-, Facebook- und Snapchat-Export komplett auslesen
const socialFile = (id) => path.join(DATA(), 'libraries', id, 'social.json');
const snapshotsFile = () => path.join(DATA(), 'social_snapshots.json');
async function socialData(id, force) {
  const lib = libById(id); const idx = getIndex(id); if (!lib) return null;
  const cached = readJson(socialFile(id), null);
  if (!force && cached && cached.v === 2 && cached.scannedAt === (idx && idx.scannedAt)) return cached;
  const exps = await social.findExports(lib.root, idx && idx.snap && idx.snap.dataDir);
  const list = [];
  for (const e of exps) { try { list.push(await social.summarize(e, lib.root)); } catch (err) { list.push({ platform: e.platform, dir: path.relative(lib.root, e.dir), error: String(err.message || err) }); } }
  // Schnappschüsse für den Vergleich „Wer ist neu, wer ist weg“ (nur Namen, lokal)
  const snaps = readJson(snapshotsFile(), []);
  for (const x of list) {
    if (x.error || !x.people) continue;
    const key = x.platform + ':' + (x.owner || '').toLowerCase(); const at = x.exportedAt || Date.now();
    const rec = { key, platform: x.platform, owner: x.owner, at, lib: id, followers: (x.people.followers || []).map((p) => p.n), following: (x.people.following || []).map((p) => p.n), friends: (x.people.friends || []).map((p) => p.n) };
    const i = snaps.findIndex((s0) => s0.key === key && s0.at === at); if (i >= 0) snaps[i] = rec; else snaps.push(rec);
  }
  writeJson(snapshotsFile(), snaps);
  const out = { v: 2, scannedAt: idx && idx.scannedAt, exports: list };
  writeJson(socialFile(id), out); return out;
}
handle('social:data', (id, force) => socialData(id, force));
handle('social:snapshots', () => readJson(snapshotsFile(), []).map((s0) => ({ key: s0.key, platform: s0.platform, owner: s0.owner, at: s0.at, lib: s0.lib, nFollowers: s0.followers.length, nFollowing: s0.following.length, nFriends: s0.friends.length })));
handle('social:compare', (key, at) => {
  const block = needPremium('social'); if (block) return block;
  const all = readJson(snapshotsFile(), []).filter((s0) => s0.key === key).sort((a, b) => a.at - b.at);
  const i = all.findIndex((s0) => s0.at === at); if (i <= 0) return { prev: null };
  const a = all[i - 1], b = all[i];
  return { prev: a.at, followers: core.socialDiff(a.followers, b.followers), following: core.socialDiff(a.following, b.following), friends: core.socialDiff(a.friends, b.friends) };
});
const expDir = (id, ei) => { const lib = libById(id); const d = readJson(socialFile(id), null); const x = d && d.exports[ei]; if (!lib || !x) throw new Error('Export nicht gefunden'); return path.join(lib.root, ...x.dir.split('/').filter((p) => p && p !== '.')); };
handle('social:section', (id, ei, rel) => { const block = needPremium('social'); if (block) return block; return social.section(expDir(id, ei), rel); });
handle('social:thread', (id, ei, tid) => { const block = needPremium('social'); if (block) return block; return social.thread(expDir(id, ei), tid); });
handle('social:csv', async (name, rows) => {
  const block = needPremium('social'); if (block) return block;
  const r = await dialog.showSaveDialog(win, { title: 'Als CSV speichern', defaultPath: String(name || 'liste').replace(/[\\/:*?"<>|]/g, '_') + '.csv', filters: [{ name: 'CSV', extensions: ['csv'] }] });
  if (r.canceled || !r.filePath) return { canceled: true };
  await fsp.writeFile(r.filePath, '\ufeff' + core.toCsv(rows), 'utf8'); return { ok: true, file: r.filePath };
});

// Premium-Werkzeuge
const needPremium = (f) => (core.allowed(f, ent()) ? null : { error: 'premium', feature: f });
handle('tool:repairList', (id) => { const idx = getIndex(id); if (!idx) return []; return idx.items.map((it) => ({ id: it.id, p: tools.repairProposal(it) })).filter((x) => x.p); });
handle('tool:repair', async (id, ids) => {
  const block = needPremium('repair'); if (block) return block;
  const lib = libById(id); const idx = getIndex(id); const want = new Set(ids); let ok = 0, fail = 0;
  const backup = path.join(DATA(), 'libraries', id, 'backup_' + new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-'));
  for (const it of idx.items) {
    if (!want.has(it.id)) continue; const p = tools.repairProposal(it); if (!p) continue;
    try { await tools.writeExifDate(path.join(lib.root, ...it.rel.split('/')), p.date, it.lat, it.lon, backup, it.rel); it.src = 'exif'; it.d = p.date; it.day = p.date.slice(0, 10); delete it.c; ok++; } catch { fail++; }
    if ((ok + fail) % 10 === 0) win.webContents.send('progress', { job: 'repair', done: ok + fail, total: want.size });
  }
  writeJson(indexFile(id), idx);
  return { ok, fail, backup };
});
handle('tool:sortCopy', async (id, ids, lang) => {
  const block = needPremium('sortcopy'); if (block) return block;
  const r = await dialog.showOpenDialog(win, { title: 'Zielordner für die sortierte Kopie', properties: ['openDirectory', 'createDirectory'] });
  if (r.canceled) return { canceled: true };
  const lib = libById(id); const idx = getIndex(id); const want = ids ? new Set(ids) : null;
  jobs.stop = false;
  const items = idx.items.filter((it) => !want || want.has(it.id));
  const res = await tools.sortCopy(lib.root, items, r.filePaths[0], lang, (p) => win.webContents.send('progress', { job: 'sortcopy', ...p }), () => jobs.stop);
  return { ...res, target: r.filePaths[0] };
});
handle('tool:duplicates', async (id) => {
  const block = needPremium('duplicates'); if (block) return block;
  const lib = libById(id); const idx = getIndex(id);
  return tools.findDuplicates(lib.root, idx.items, (p) => win.webContents.send('progress', { job: 'duplicates', ...p }));
});

// Aufs Handy
let phoneSrv = null;
handle('phone:start', async () => {
  const block = needPremium('phone'); if (block) return block;
  if (phoneSrv) return { links: phoneSrv.links, port: phoneSrv.port };
  const s = readJson(settingsFile(), {});
  const key = s.phoneKey || phone.newKey(); if (!s.phoneKey) writeJson(settingsFile(), { ...s, phoneKey: key });
  const api = { key, rendererDir: RENDERER, libraries: () => libs(), index: async (id) => getIndex(id), snap: async (id) => snapData(id), favs: async (id) => readJson(favFile(id), []), thumbDir };
  for (let port = 8765; port < 8775; port++) { try { phoneSrv = await phone.startPhoneServer(api, port); break; } catch { /* Port belegt */ } }
  if (!phoneSrv) return { error: 'Kein freier Port gefunden (8765–8774).' };
  return { links: phoneSrv.links, port: phoneSrv.port };
});
handle('phone:stop', () => { if (phoneSrv) { phoneSrv.server.close(); phoneSrv = null; } return true; });

// Microsoft Store
const hwnd = () => { try { return win.getNativeWindowHandle().readBigUInt64LE(0).toString(); } catch { return '0'; } };
handle('store:state', async () => { const s = await store.storeState(hwnd()); ownedCache = s.owned || []; const cur = readJson(settingsFile(), {}); if (s.store && !s.error) writeJson(settingsFile(), { ...cur, owned: ownedCache }); else if (cur.owned) ownedCache = cur.owned; return { ...s, ent: ent() }; });
// 1.5.0: Danke-Geschenke (Store-Add-ons tip_small/medium/large, Verbrauchsgut) und offizielles Bewertungsfenster
handle('store:tips', async () => store.tips(hwnd()));
handle('store:tip', async (token) => store.tip(token, hwnd()));
handle('store:review', async () => store.review(hwnd()));
handle('store:buy', async (token) => { const s = await store.storeBuy(token, hwnd()); ownedCache = s.owned || ownedCache; writeJson(settingsFile(), { ...readJson(settingsFile(), {}), owned: ownedCache }); return { ...s, ent: ent() }; });

app.whenReady().then(() => {
  ownedCache = readJson(settingsFile(), {}).owned || [];
  registerProtocol(); createWindow();
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on('window-all-closed', () => { if (phoneSrv) phoneSrv.server.close(); if (process.platform !== 'darwin') app.quit(); });
