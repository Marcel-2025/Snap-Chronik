'use strict';
// 1.2.1: Bildgröße aus dem Dateikopf lesen (JPEG mit EXIF-Drehung, PNG, GIF, WebP) – ohne das ganze Bild zu laden.
// Dient zum Prüfen, ob ein Windows-Vorschaubild das ganze Bild zeigt (gleiches Seitenverhältnis) oder nur einen Ausschnitt.
const fs = require('fs');

function readHead(file, n = 256 * 1024) {
  const fd = fs.openSync(file, 'r');
  try { const b = Buffer.alloc(n); const r = fs.readSync(fd, b, 0, n, 0); return b.subarray(0, r); } finally { fs.closeSync(fd); }
}

function exifOrientation(b, start, len) {
  // b[start..] = "Exif\0\0" + TIFF
  if (b.toString('latin1', start, start + 4) !== 'Exif') return 1;
  const t = start + 6; const le = b.toString('latin1', t, t + 2) === 'II';
  const u16 = (o) => (le ? b.readUInt16LE(o) : b.readUInt16BE(o)); const u32 = (o) => (le ? b.readUInt32LE(o) : b.readUInt32BE(o));
  if (t + 8 > b.length) return 1;
  const ifd = t + u32(t + 4); if (ifd + 2 > b.length) return 1;
  const n = u16(ifd);
  for (let i = 0; i < n; i++) { const e = ifd + 2 + i * 12; if (e + 12 > Math.min(b.length, start + len)) break; if (u16(e) === 0x0112) return u16(e + 8) || 1; }
  return 1;
}

/** { w, h } nach EXIF-Drehung oder null. */
function sizeOfBuffer(b) {
  if (b.length < 24) return null;
  // PNG
  if (b[0] === 0x89 && b.toString('latin1', 1, 4) === 'PNG') return { w: b.readUInt32BE(16), h: b.readUInt32BE(20) };
  // GIF
  if (b.toString('latin1', 0, 3) === 'GIF') return { w: b.readUInt16LE(6), h: b.readUInt16LE(8) };
  // WebP
  if (b.toString('latin1', 0, 4) === 'RIFF' && b.toString('latin1', 8, 12) === 'WEBP') {
    const k = b.toString('latin1', 12, 16);
    if (k === 'VP8X') return { w: 1 + b.readUIntLE(24, 3), h: 1 + b.readUIntLE(27, 3) };
    if (k === 'VP8 ') return { w: b.readUInt16LE(26) & 0x3fff, h: b.readUInt16LE(28) & 0x3fff };
    if (k === 'VP8L') { const v = b.readUInt32LE(21); return { w: 1 + (v & 0x3fff), h: 1 + ((v >> 14) & 0x3fff) }; }
    return null;
  }
  // JPEG
  if (b[0] === 0xff && b[1] === 0xd8) {
    let o = 2; let orient = 1;
    while (o + 4 <= b.length) {
      if (b[o] !== 0xff) { o++; continue; }
      const mk = b[o + 1]; if (mk === 0xff) { o++; continue; }
      if (mk === 0xd8 || (mk >= 0xd0 && mk <= 0xd7) || mk === 0x01) { o += 2; continue; }
      const len = b.readUInt16BE(o + 2);
      if (mk === 0xe1) orient = exifOrientation(b, o + 4, len - 2);
      if ((mk >= 0xc0 && mk <= 0xcf) && mk !== 0xc4 && mk !== 0xc8 && mk !== 0xcc) {
        if (o + 9 > b.length) return null;
        const h = b.readUInt16BE(o + 5), w = b.readUInt16BE(o + 7);
        return orient >= 5 && orient <= 8 ? { w: h, h: w } : { w, h };
      }
      o += 2 + len;
    }
  }
  return null;
}


// 1.4.1: Sofort-Vorschau – die kleine Vorschau, die Kameras/Handys in jedes JPEG schreiben (EXIF IFD1).
// Liest nur den Dateianfang. Damit Chromium die Drehung richtig anzeigt, bekommt die Vorschau ein Mini-EXIF mit der Drehung des Originals.
function exifThumbBuffer(b) {
  if (!(b[0] === 0xff && b[1] === 0xd8)) return null;
  let o = 2;
  while (o + 4 <= b.length) {
    if (b[o] !== 0xff) return null;
    const mk = b[o + 1]; const len = b.readUInt16BE(o + 2);
    if (mk === 0xda || mk === 0xd9) return null;
    if (mk === 0xe1 && b.toString('latin1', o + 4, o + 8) === 'Exif') {
      const t = o + 10; if (t + 8 > b.length) return null;
      const le = b.toString('latin1', t, t + 2) === 'II';
      const u16 = (x) => (le ? b.readUInt16LE(x) : b.readUInt16BE(x)); const u32 = (x) => (le ? b.readUInt32LE(x) : b.readUInt32BE(x));
      const ifd0 = t + u32(t + 4); if (ifd0 + 2 > b.length) return null;
      const n0 = u16(ifd0); let orient = 1;
      for (let i = 0; i < n0; i++) { const e = ifd0 + 2 + i * 12; if (e + 12 > b.length) return null; if (u16(e) === 0x0112) orient = u16(e + 8) || 1; }
      const nx = ifd0 + 2 + n0 * 12; if (nx + 4 > b.length) return null;
      const off1 = u32(nx); if (!off1) return null; const ifd1 = t + off1; if (ifd1 + 2 > b.length) return null;
      const n1 = u16(ifd1); let jo = 0, jl = 0;
      for (let i = 0; i < n1; i++) { const e = ifd1 + 2 + i * 12; if (e + 12 > b.length) return null; const tag = u16(e); if (tag === 0x0201) jo = u32(e + 8); if (tag === 0x0202) jl = u32(e + 8); }
      if (!jo || !jl || t + jo + jl > b.length) return null;
      const th = b.subarray(t + jo, t + jo + jl); if (!(th[0] === 0xff && th[1] === 0xd8)) return null;
      if (orient === 1) return { jpeg: Buffer.from(th), orient };
      // Mini-EXIF (Little Endian) mit nur dem Drehungs-Eintrag vor die Vorschau setzen
      const tiff = Buffer.alloc(26); tiff.write('II', 0, 'latin1'); tiff.writeUInt16LE(42, 2); tiff.writeUInt32LE(8, 4); tiff.writeUInt16LE(1, 8);
      tiff.writeUInt16LE(0x0112, 10); tiff.writeUInt16LE(3, 12); tiff.writeUInt32LE(1, 14); tiff.writeUInt16LE(orient, 18); tiff.writeUInt32LE(0, 22);
      const app1 = Buffer.concat([Buffer.from([0xff, 0xe1, 0, 0]), Buffer.from('Exif\0\0', 'latin1'), tiff]); app1.writeUInt16BE(app1.length - 2, 2);
      return { jpeg: Buffer.concat([th.subarray(0, 2), app1, th.subarray(2)]), orient };
    }
    o += 2 + len;
  }
  return null;
}
/** Sofort-Vorschau oder null, wenn keine da ist oder sie nicht das ganze Bild zeigt (Ränder/Ausschnitt). */
function exifThumb(file) {
  try {
    const b = readHead(file, 160 * 1024); const r = exifThumbBuffer(b); if (!r) return null;
    const full = sizeOfBuffer(b); const th = sizeOfBuffer(r.jpeg); if (!full || !th) return null;
    const a = full.w / full.h, c = th.w / th.h; if (Math.abs(a - c) > 0.03 * Math.max(a, c)) return null;
    return r.jpeg;
  } catch { return null; }
}

function sizeOf(file) { try { return sizeOfBuffer(readHead(file)); } catch { return null; } }

module.exports = { sizeOf, sizeOfBuffer, exifThumb, exifThumbBuffer };
