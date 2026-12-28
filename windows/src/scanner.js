// Snap Chronik – Ordner einlesen (läuft im Main-Prozess).
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const crypto = require('crypto');
const exifr = require('exifr');
const core = require('./core');

const IMG = new Set(['.jpg', '.jpeg', '.png', '.heic', '.heif', '.webp', '.gif', '.bmp', '.avif', '.tif', '.tiff']);
const VID = new Set(['.mp4', '.mov', '.m4v', '.3gp', '.avi', '.mkv', '.webm']);
const EXIF_EXT = new Set(['.jpg', '.jpeg', '.heic', '.heif', '.tif', '.tiff', '.png', '.webp', '.avif']);
const SKIP_DIRS = new Set(['node_modules', '.dropbox.cache', '$RECYCLE.BIN', 'System Volume Information', 'Thumbs', '.thumbnails', '_to_delete', '.git']);

const pad = core.pad;
const localStamp = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
const idOf = (rel) => crypto.createHash('sha1').update(rel.toLowerCase()).digest('hex').slice(0, 16);
const plausible = (d) => d instanceof Date && !isNaN(d) && d.getFullYear() >= 1995 && d.getTime() <= Date.now() + 86400000;

async function walk(root, onDir) {
  const files = []; const stack = [root]; let dirs = 0;
  while (stack.length) {
    const dir = stack.pop(); let ents;
    try { ents = await fsp.readdir(dir, { withFileTypes: true }); } catch { continue; }
    dirs++; if (onDir && dirs % 20 === 0) onDir(dirs, files.length);
    for (const e of ents) {
      const p = path.join(dir, e.name);
      if (e.isDirectory()) { if (!SKIP_DIRS.has(e.name) && !e.name.startsWith('.')) stack.push(p); }
      else if (e.isFile()) files.push(p);
    }
  }
  return files;
}

/** Erstellungszeit aus dem mvhd-Block einer MP4/MOV-Datei (UTC) – liest nur Anfang und Ende der Datei. */
async function mp4Created(file, size) {
  let fh;
  try {
    fh = await fsp.open(file, 'r');
    const chunks = [];
    const head = Buffer.alloc(Math.min(size, 512 * 1024)); await fh.read(head, 0, head.length, 0); chunks.push(head);
    if (size > head.length) { const n = Math.min(size - head.length, 2 * 1024 * 1024); const tail = Buffer.alloc(n); await fh.read(tail, 0, n, size - n); chunks.push(tail); }
    for (const b of chunks) {
      const i = b.indexOf('mvhd');
      if (i < 0 || i + 20 > b.length) continue;
      const ver = b[i + 4];
      const secs = ver === 1 ? Number(b.readBigUInt64BE(i + 8)) : b.readUInt32BE(i + 8);
      if (secs > 0) { const d = new Date((secs - 2082844800) * 1000); if (plausible(d)) return d; }
    }
  } catch { /* ignorieren */ } finally { if (fh) await fh.close().catch(() => {}); }
  return null;
}

async function pool(items, n, fn, onTick) {
  let i = 0, done = 0;
  const workers = Array.from({ length: n }, async () => {
    while (i < items.length) { const k = i++; await fn(items[k], k); done++; if (onTick && done % 25 === 0) onTick(done); }
  });
  await Promise.all(workers);
}

/**
 * Liest einen Ordner ein. onProgress({phase, done, total, current}) wird regelmäßig aufgerufen.
 * Rückgabe: { items, snap: {historyFile, dataDir} | null, stats }
 */
async function scan(root, onProgress = () => {}, shouldStop = () => false, prev = null) {
  onProgress({ phase: 'walk', done: 0, total: 0 });
  const all = await walk(root, (dirs, files) => onProgress({ phase: 'walk', done: files, total: 0, dirs }));
  const relOf = (f) => path.relative(root, f).split(path.sep).join('/');
  // 1.3.0: Abgleich – unveränderte Dateien (gleicher Pfad, gleiche Größe, gleiches Änderungsdatum) aus dem bisherigen Index übernehmen
  const overlays = new Map();
  const media = [];
  for (const f of all) {
    const ext = path.extname(f).toLowerCase();
    const sn = core.snapName(path.basename(f));
    if (sn && sn.kind === 'overlay') { overlays.set(sn.key, f); continue; }
    if (IMG.has(ext) || VID.has(ext)) media.push(f);
  }
  const files = [];
  await pool(media, 24, async (f) => { try { const st = await fsp.stat(f); files.push({ f, rel: relOf(f), size: st.size, mt: Math.round(st.mtimeMs), st }); } catch { /* weg */ } });
  let plan = null; const prevBy = new Map();
  if (prev && Array.isArray(prev.items)) {
    for (const it of prev.items) prevBy.set(it.rel, it);
    plan = core.planSync(new Map(prev.items.map((it) => [it.rel, { size: it.size, mt: it.mt || 0 }])), files);
    if (plan.same) return { unchanged: true, items: prev.items, added: [], removed: [], changed: [] };
  }
  const todo = plan ? plan.todo : files;
  // Snapchat-Export?
  let history = null, historyFile = null;
  const hist = all.find((f) => path.basename(f).toLowerCase() === 'memories_history.json');
  if (hist && todo.length) {
    try {
      const raw = JSON.parse(await fsp.readFile(hist, 'utf8'));
      history = new Map();
      for (const e of raw['Saved Media'] || []) { const h = core.snapHistoryEntry(e); if (h) history.set(h.key, h); }
      historyFile = hist;
    } catch { history = null; }
  }
  // Instagram-/Facebook-Export? (JSON mit uri + creation_timestamp oder HTML-Seiten mit Datum unter dem Bild)
  const meta = new Map(); const metaFiles = [];
  for (const f of todo.length ? all : []) {
    const rel0 = relOf(f);
    const pf = core.metaPlatform(rel0); if (!pf) continue;
    try { const st0 = await fsp.stat(f); if (st0.size > 80 * 1024 * 1024) continue; const txt = await fsp.readFile(f, 'utf8'); let es; if (rel0.toLowerCase().endsWith('.html')) { if (!/(src|href)="(?!https?:|data:)[^"]+\.(jpe?g|png|webp|heic|gif|mp4|mov)"/i.test(txt)) continue; es = core.metaHtmlEntries(txt, pf); } else es = core.metaEntries(JSON.parse(txt), pf); if (es.length) metaFiles.push({ rel: rel0, platform: pf, count: es.length }); for (const e of es) if (!meta.has(e.key)) meta.set(e.key, e); } catch { /* keine gültige JSON */ }
  }
  const items = new Array(todo.length);
  const total = todo.length;
  onProgress({ phase: 'read', done: 0, total });
  let last = '';
  await pool(todo, 12, async (fo, k) => {
    if (shouldStop()) return;
    const { f, rel, st } = fo;
    const ext = path.extname(f).toLowerCase();
    const base = path.basename(f);
    const t = VID.has(ext) ? 'v' : 'p';
    let date = null, src = null, lat = null, lon = null;
    const sn = core.snapName(base);
    const h = sn && history ? history.get(sn.key) : null;
    if (h) { date = new Date(h.utc); src = 'snap'; lat = h.lat; lon = h.lon; }
    const me = !h && meta.size ? meta.get(core.metaKey(rel)) : null;
    if (me) { date = new Date(me.ts * 1000); src = me.platform; if (me.lat != null) { lat = me.lat; lon = me.lon; } }
    if (!date && t === 'p' && EXIF_EXT.has(ext)) {
      try {
        const x = await exifr.parse(f, { pick: ['DateTimeOriginal', 'CreateDate', 'latitude', 'longitude', 'GPSLatitude', 'GPSLongitude', 'GPSLatitudeRef', 'GPSLongitudeRef'], gps: true });
        if (x) {
          const dd = x.DateTimeOriginal || x.CreateDate;
          if (plausible(dd)) { date = dd; src = 'exif'; }
          if (typeof x.latitude === 'number' && (x.latitude || x.longitude)) { lat = x.latitude; lon = x.longitude; }
        }
      } catch { /* kein EXIF */ }
    }
    if (!date && t === 'v') { const d = await mp4Created(f, st.size); if (d) { date = d; src = 'video'; } }
    if (!date) { const fn = core.dateFromFilename(base); if (fn) { date = new Date(fn.replace(' ', 'T')); src = 'name'; } }
    const folders = rel.split('/').slice(0, -1);
    if (!date) {
      // Ohne Datum: lieber in den Zeitraum des Ordnernamens einordnen als beim Kopierdatum („heute“) – bleibt in „Prüfen“ markiert
      let fr = null; for (const f of folders) { const r = core.parseFolderRange(f); if (r) fr = r; }
      if (fr) { date = new Date(fr.from + 'T12:00:00'); src = 'folder'; } else { date = st.mtime; src = 'mtime'; }
    }
    const d = localStamp(date);
    const album = [...folders].reverse().find((x) => !core.isGenericFolder(x) && !core.isCheckFolder(x)) || null;
    const chk = core.checkDate(d, src, folders);
    const it = { id: idOf(rel), rel, t, d, day: d.slice(0, 10), src, size: st.size, mt: fo.mt };
    if (lat != null) { it.lat = +lat.toFixed(5); it.lon = +lon.toFixed(5); }
    if (album) it.album = album;
    if (chk.status !== 'ok') { it.c = chk.status; if (chk.range) it.cr = [chk.range.from, chk.range.to]; }
    const ov = sn ? overlays.get(sn.key) : null;
    if (ov) it.o = path.relative(root, ov).split(path.sep).join('/');
    items[k] = it; last = rel;
  }, (done) => onProgress({ phase: 'read', done, total, current: last }));
  let fresh = items.filter(Boolean);
  if (plan) {
    // übernommene Einträge: Änderungsdatum nachtragen, Sticker neu zuordnen
    const kept = plan.keep.map((fo) => { const it = { ...prevBy.get(fo.rel), mt: fo.mt }; const sn = core.snapName(path.basename(fo.f)); const ov = sn ? overlays.get(sn.key) : null; if (ov) it.o = relOf(ov); else delete it.o; return it; });
    fresh = fresh.concat(kept);
  }
  const list = fresh.sort((a, b) => (a.d < b.d ? 1 : a.d > b.d ? -1 : 0));
  const stats = {
    total: list.length, videos: list.filter((x) => x.t === 'v').length, photos: list.filter((x) => x.t === 'p').length,
    withLocation: list.filter((x) => x.lat != null).length, withOverlay: list.filter((x) => x.o).length,
    bySrc: list.reduce((a, x) => ((a[x.src] = (a[x.src] || 0) + 1), a), {}),
    check: list.filter((x) => x.c).length,
  };
  stats.meta = metaFiles;
  if (plan) {
    const ids = new Set(prev.items.map((x) => x.id));
    const changed = plan.todo.filter((fo) => prevBy.has(fo.rel)).map((fo) => prevBy.get(fo.rel).id);
    const added = items.filter((x) => x && !ids.has(x.id)).map((x) => x.id);
    const removed = plan.gone.map((rel) => prevBy.get(rel).id);
    const snapPrev = prev.snap || null;
    return { items: list, snap: historyFile ? { historyFile: relOf(historyFile), dataDir: path.relative(root, path.dirname(historyFile)).split(path.sep).join('/') } : snapPrev, stats: { ...stats, meta: metaFiles.length ? metaFiles : (prev.stats && prev.stats.meta) || [] }, added, removed, changed };
  }
  return { items: list, snap: historyFile ? { historyFile: path.relative(root, historyFile).split(path.sep).join('/'), dataDir: path.relative(root, path.dirname(historyFile)).split(path.sep).join('/') } : null, stats };
}

/** Schneller Inhalts-Fingerabdruck (Größe + erste und letzte 64 KB) für die Duplikat-Suche. */
async function quickHash(file) {
  const st = await fsp.stat(file); const h = crypto.createHash('sha1'); h.update(String(st.size));
  const fh = await fsp.open(file, 'r');
  try {
    const n = Math.min(65536, st.size); const a = Buffer.alloc(n); await fh.read(a, 0, n, 0); h.update(a);
    if (st.size > 131072) { const b = Buffer.alloc(65536); await fh.read(b, 0, 65536, st.size - 65536); h.update(b); }
  } finally { await fh.close(); }
  return h.digest('hex').slice(0, 24);
}

module.exports = { scan, quickHash, IMG, VID, mp4Created, localStamp, pool };
