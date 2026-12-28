// Snap Chronik – Werkzeuge: Datum reparieren, sortiert kopieren, Duplikate.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const piexif = require('piexifjs');
const core = require('./core');
const { quickHash, pool } = require('./scanner');

/** Vorschlag für ein reparierbares Datum: Snapchat-/Dateinamen-Datum, sonst Mitte des Ordner-Zeitraums. Nur JPG ohne EXIF-Datum. */
function repairProposal(it) {
  if (it.t !== 'p' || !/\.jpe?g$/i.test(it.rel) || it.src === 'exif') return null;
  if (it.src === 'snap' || it.src === 'name' || it.src === 'video') return { date: it.d, why: it.src === 'snap' ? 'Snapchat-Export' : 'Dateiname' };
  if (it.cr) { // aus dem Ordnernamen
    const a = new Date(it.cr[0] + 'T12:00:00'), b = new Date(it.cr[1] + 'T12:00:00');
    const m = new Date((a.getTime() + b.getTime()) / 2);
    const s = `${m.getFullYear()}-${core.pad(m.getMonth() + 1)}-${core.pad(m.getDate())} 12:00:00`;
    return { date: s, why: 'Ordnername ' + core.fmtRange(it.cr[0], it.cr[1]) };
  }
  return null;
}

function toRational(v) { const d = 1000000; return [Math.round(v * d), d]; }
function dms(v) { const t = Math.round(Math.abs(v) * 3600 * 1000) / 1000; const deg = Math.floor(t / 3600); const min = Math.floor((t - deg * 3600) / 60); const sec = +(t - deg * 3600 - min * 60).toFixed(3); return [[deg, 1], [min, 1], toRational(sec)]; }

/** Schreibt Aufnahmedatum (und Ort) in eine JPG-Datei. Vorher Sicherung in backupDir. Dateidatum bleibt erhalten. */
async function writeExifDate(file, dateStr, lat, lon, backupDir, relForBackup) {
  const st = await fsp.stat(file);
  const buf = await fsp.readFile(file);
  if (backupDir) { const b = path.join(backupDir, relForBackup); await fsp.mkdir(path.dirname(b), { recursive: true }); if (!fs.existsSync(b)) await fsp.writeFile(b, buf); }
  const bin = buf.toString('binary');
  let ex; try { ex = piexif.load(bin); } catch { ex = { '0th': {}, Exif: {}, GPS: {}, '1st': {}, thumbnail: null }; }
  const s = dateStr.replace(/-/g, ':').slice(0, 19);
  const off = -new Date(dateStr.replace(' ', 'T')).getTimezoneOffset();
  const offStr = (off >= 0 ? '+' : '-') + core.pad(Math.floor(Math.abs(off) / 60)) + ':' + core.pad(Math.abs(off) % 60);
  ex.Exif[piexif.ExifIFD.DateTimeOriginal] = s; ex.Exif[piexif.ExifIFD.DateTimeDigitized] = s; ex['0th'][piexif.ImageIFD.DateTime] = s;
  if (piexif.TAGS && piexif.TAGS.Exif && piexif.TAGS.Exif[0x9011]) ex.Exif[0x9011] = offStr; // OffsetTimeOriginal (nur wenn piexif das Feld kennt)
  if (lat != null && lon != null && !(ex.GPS && ex.GPS[piexif.GPSIFD.GPSLatitude])) {
    ex.GPS = { [piexif.GPSIFD.GPSVersionID]: [2, 3, 0, 0], [piexif.GPSIFD.GPSLatitudeRef]: lat >= 0 ? 'N' : 'S', [piexif.GPSIFD.GPSLatitude]: dms(lat), [piexif.GPSIFD.GPSLongitudeRef]: lon >= 0 ? 'E' : 'W', [piexif.GPSIFD.GPSLongitude]: dms(lon) };
  }
  let bytes; try { bytes = piexif.dump(ex); } catch { delete ex['0th'][0x8825]; ex.thumbnail = null; ex['1st'] = {}; bytes = piexif.dump(ex); }
  const out = Buffer.from(piexif.insert(bytes, bin), 'binary');
  await fsp.writeFile(file, out);
  await fsp.utimes(file, st.atime, st.mtime);
}

/** Kopiert Einträge sortiert nach Jahr/Monat in targetRoot. Vorhandene Ziele werden übersprungen. */
async function sortCopy(root, items, targetRoot, lang, onProgress, shouldStop) {
  let copied = 0, skipped = 0, failed = 0, done = 0;
  const used = new Set();
  await pool(items, 6, async (it) => {
    if (shouldStop && shouldStop()) return;
    let rel = core.sortedTarget(it.d, path.basename(it.rel), lang);
    let n = 1; while (used.has(rel.toLowerCase())) { n++; rel = rel.replace(/(\.[^.]+)$/, ` (${n})$1`); }
    used.add(rel.toLowerCase());
    const dst = path.join(targetRoot, ...rel.split('/'));
    try {
      if (fs.existsSync(dst)) { skipped++; }
      else { await fsp.mkdir(path.dirname(dst), { recursive: true }); await fsp.copyFile(path.join(root, ...it.rel.split('/')), dst, fs.constants.COPYFILE_EXCL); const st = await fsp.stat(path.join(root, ...it.rel.split('/'))); await fsp.utimes(dst, st.atime, st.mtime); copied++; }
    } catch { failed++; }
    done++; if (done % 20 === 0) onProgress({ done, total: items.length });
  });
  onProgress({ done: items.length, total: items.length });
  return { copied, skipped, failed };
}

/** Duplikate: erst nach Größe gruppieren, dann nur gleich große Dateien per Fingerabdruck vergleichen. */
async function findDuplicates(root, items, onProgress) {
  const bySize = new Map();
  for (const it of items) { const k = it.size; if (!bySize.has(k)) bySize.set(k, []); bySize.get(k).push(it); }
  const cand = [...bySize.values()].filter((g) => g.length > 1).flat();
  const byHash = new Map(); let done = 0;
  await pool(cand, 8, async (it) => {
    try { const h = await quickHash(path.join(root, ...it.rel.split('/'))); if (!byHash.has(h)) byHash.set(h, []); byHash.get(h).push(it.id); } catch { /* fehlt */ }
    done++; if (done % 20 === 0) onProgress({ done, total: cand.length });
  });
  return [...byHash.values()].filter((g) => g.length > 1);
}

module.exports = { repairProposal, writeExifDate, sortCopy, findDuplicates };
