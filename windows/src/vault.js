'use strict';
// 1.4.3: Privater Bereich (Windows).
// Dateien werden verschlüsselt (AES-256-CTR, eigener Schlüssel je PC, mit Windows DPAPI geschützt) in den App Datenordner
// kopiert und das Original danach gelöscht. Explorer, die Fotos App und die Windows Suche sehen nur unlesbare .scv Dateien.
// CTR erlaubt das Entschlüsseln ab jeder Stelle, damit Videos spulbar bleiben.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const crypto = require('crypto');

const MAGIC = Buffer.from('SCV1');
const HEAD = MAGIC.length + 16;

function ivAt(iv, offset) {
  // Zähler (128 Bit, Big Endian) um offset/16 Blöcke erhöhen
  const out = Buffer.from(iv); let add = BigInt(Math.floor(offset / 16));
  for (let i = 15; i >= 0 && add > 0n; i--) { const s = BigInt(out[i]) + (add & 0xffn); out[i] = Number(s & 0xffn); add = (add >> 8n) + (s >> 8n); }
  return out;
}

class Vault {
  /** dir: Ablageordner, key: 32 Byte Buffer */
  constructor(dir, key) { this.dir = dir; this.key = key; fs.mkdirSync(dir, { recursive: true }); }
  idxFile() { return path.join(this.dir, 'index.scv'); }

  encryptBuffer(buf) { const iv = crypto.randomBytes(16); const c = crypto.createCipheriv('aes-256-ctr', this.key, iv); return Buffer.concat([MAGIC, iv, c.update(buf), c.final()]); }
  decryptBuffer(buf) { if (!buf.subarray(0, 4).equals(MAGIC)) throw new Error('kein Tresor'); const d = crypto.createDecipheriv('aes-256-ctr', this.key, buf.subarray(4, HEAD)); return Buffer.concat([d.update(buf.subarray(HEAD)), d.final()]); }

  list() {
    try { const l = JSON.parse(this.decryptBuffer(fs.readFileSync(this.idxFile())).toString('utf8')); return l.filter((e) => fs.existsSync(path.join(this.dir, e.file))).sort((a, b) => (a.d < b.d ? 1 : a.d > b.d ? -1 : 0)); } catch { return []; }
  }
  save(list) { const tmp = this.idxFile() + '.tmp'; fs.writeFileSync(tmp, this.encryptBuffer(Buffer.from(JSON.stringify(list), 'utf8'))); fs.renameSync(tmp, this.idxFile()); }

  async encryptFile(src, dst) {
    const iv = crypto.randomBytes(16); const c = crypto.createCipheriv('aes-256-ctr', this.key, iv);
    await new Promise((res, rej) => {
      const out = fs.createWriteStream(dst); out.write(Buffer.concat([MAGIC, iv]));
      fs.createReadStream(src).on('error', rej).pipe(c).on('error', rej).pipe(out).on('error', rej).on('finish', res);
    });
  }
  /** Entschlüsselter Lesestrom ab start bis end (beide einschließlich), für Range Anfragen. */
  stream(e, start, end) {
    const f = path.join(this.dir, e.file); const fd = fs.openSync(f, 'r'); const iv = Buffer.alloc(16); fs.readSync(fd, iv, 0, 16, 4); fs.closeSync(fd);
    const aligned = start - (start % 16); const d = crypto.createDecipheriv('aes-256-ctr', this.key, ivAt(iv, aligned));
    let skip = start - aligned;
    const src = fs.createReadStream(f, { start: HEAD + aligned, end: HEAD + end });
    const { Transform } = require('stream');
    const cut = new Transform({ transform(ch, _e, cb) { if (skip) { const n = Math.min(skip, ch.length); ch = ch.subarray(n); skip -= n; } cb(null, ch); } });
    return src.pipe(d).pipe(cut);
  }
  plainSize(e) { return fs.statSync(path.join(this.dir, e.file)).size - HEAD; }
  async readAll(e) { return this.decryptBuffer(await fsp.readFile(path.join(this.dir, e.file))); }

  /**
   * Verschiebt Dateien hinein. items: [{ id, src (voller Pfad), name, d, t, lat, lon }]
   * Original wird erst gelöscht, wenn die verschlüsselte Kopie vollständig ist und sich prüfen ließ.
   */
  async add(items) {
    const list = this.list(); const moved = []; const failed = [];
    for (const it of items) {
      const id = crypto.randomUUID(); const file = id + '.scv'; const dst = path.join(this.dir, file);
      try {
        const st = await fsp.stat(it.src);
        await this.encryptFile(it.src, dst);
        if ((await fsp.stat(dst)).size !== st.size + HEAD) throw new Error('Größe passt nicht');
        // Stichprobe: Anfang entschlüsseln und mit dem Original vergleichen
        const n = Math.min(4096, st.size); const a = Buffer.alloc(n); const fd = await fsp.open(it.src, 'r'); await fd.read(a, 0, n, 0); await fd.close();
        const b = await new Promise((res, rej) => { const parts = []; this.stream({ file }, 0, n - 1).on('data', (c) => parts.push(c)).on('end', () => res(Buffer.concat(parts))).on('error', rej); });
        if (!a.equals(b)) throw new Error('Prüfung fehlgeschlagen');
        list.push({ id, file, name: it.name || path.basename(it.src), d: it.d || '', t: it.t === 'v' ? 'v' : 'p', lat: it.lat ?? null, lon: it.lon ?? null, added: Date.now(), size: st.size, from: it.id || null });
        this.save(list);
        await fsp.unlink(it.src);
        moved.push(it.id);
      } catch (err) {
        try { await fsp.unlink(dst); } catch { /* */ }
        const l2 = list.filter((x) => x.id !== id); if (l2.length !== list.length) { list.length = 0; list.push(...l2); this.save(list); }
        failed.push({ id: it.id, error: String(err && err.message || err) });
      }
    }
    return { moved, failed };
  }

  /** Zurück auf die Festplatte (Ordner targetDir), Datum der Aufnahme als Dateidatum. */
  async restore(id, targetDir) {
    const list = this.list(); const e = list.find((x) => x.id === id); if (!e) return null;
    await fsp.mkdir(targetDir, { recursive: true });
    const ext = path.extname(e.name); const base = path.basename(e.name, ext); let t = path.join(targetDir, e.name); let n = 1;
    while (fs.existsSync(t)) t = path.join(targetDir, `${base} (${n++})${ext}`);
    await new Promise((res, rej) => this.stream(e, 0, Math.max(0, this.plainSize(e) - 1)).on('error', rej).pipe(fs.createWriteStream(t)).on('finish', res).on('error', rej));
    if (e.size === 0) await fsp.writeFile(t, Buffer.alloc(0));
    const when = Date.parse((e.d || '').replace(' ', 'T')); if (!isNaN(when)) { try { await fsp.utimes(t, new Date(when), new Date(when)); } catch { /* */ } }
    await this.remove(id);
    return t;
  }
  async remove(id) { const list = this.list(); const e = list.find((x) => x.id === id); if (e) { try { await fsp.unlink(path.join(this.dir, e.file)); } catch { /* */ } } this.save(list.filter((x) => x.id !== id)); }
}

/** PIN Prüfung: scrypt mit Salz, nie im Klartext gespeichert. */
function pinHash(pin, salt) { salt = salt || crypto.randomBytes(16).toString('hex'); return { salt, hash: crypto.scryptSync(String(pin), salt, 32).toString('hex') }; }
function pinOk(pin, rec) { if (!rec || !rec.salt) return false; const h = crypto.scryptSync(String(pin), rec.salt, 32); return crypto.timingSafeEqual(h, Buffer.from(rec.hash, 'hex')); }

module.exports = { Vault, ivAt, pinHash, pinOk, HEAD };
