// „Aufs Handy“: kleiner Webserver im WLAN. Zeigt dieselbe Oberfläche (nur lesen) auf dem Handy.
// Schutz: Schlüssel im Link setzt ein Cookie; ohne Cookie gibt es nichts. Videos mit Range-Anfragen (spulbar).
const http = require('http');
const fs = require('fs');
const path = require('path');
const os = require('os');
const crypto = require('crypto');

const TYPES = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.png': 'image/png', '.gif': 'image/gif', '.webp': 'image/webp', '.heic': 'image/heic', '.svg': 'image/svg+xml', '.mp4': 'video/mp4', '.mov': 'video/quicktime', '.m4v': 'video/mp4', '.webm': 'video/webm' };

function lanAddresses() {
  const out = [];
  for (const [name, list] of Object.entries(os.networkInterfaces())) {
    for (const a of list || []) {
      if (a.family !== 'IPv4' || a.internal) continue;
      if (/^(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)/.test(a.address)) out.push({ ip: a.address, name });
    }
  }
  // WLAN zuerst
  return out.sort((a, b) => (/wi-?fi|wlan/i.test(b.name) ? 1 : 0) - (/wi-?fi|wlan/i.test(a.name) ? 1 : 0));
}

function sendFile(req, res, file) {
  fs.stat(file, (err, st) => {
    if (err || !st.isFile()) { res.writeHead(404); return res.end('404'); }
    const type = TYPES[path.extname(file).toLowerCase()] || 'application/octet-stream';
    const range = req.headers.range && req.headers.range.match(/bytes=(\d*)-(\d*)/);
    let start = 0, end = st.size - 1, code = 200;
    const h = { 'Content-Type': type, 'Accept-Ranges': 'bytes', 'Cache-Control': type.startsWith('text/html') ? 'no-cache' : 'max-age=86400' };
    if (range) {
      if (range[1] !== '') { start = +range[1]; if (range[2] !== '') end = Math.min(+range[2], st.size - 1); }
      else if (range[2] !== '') start = Math.max(0, st.size - +range[2]);
      if (start >= st.size) { res.writeHead(416, { 'Content-Range': `bytes */${st.size}` }); return res.end(); }
      code = 206; h['Content-Range'] = `bytes ${start}-${end}/${st.size}`;
    }
    h['Content-Length'] = end - start + 1;
    res.writeHead(code, h);
    if (req.method === 'HEAD') return res.end();
    fs.createReadStream(file, { start, end }).on('error', () => res.destroy()).pipe(res);
  });
}

/**
 * api: { rendererDir, libraries(): [{id,name,root}], index(id) -> object, snap(id) -> object, thumbDir(id) -> dir, key }
 */
function startPhoneServer(api, port = 8765) {
  return new Promise((resolve, reject) => {
    const key = api.key;
    const server = http.createServer(async (req, res) => {
      try {
        const u = new URL(req.url, 'http://x');
        const p = decodeURIComponent(u.pathname);
        const local = /^(::1|127\.|::ffff:127\.)/.test(req.socket.remoteAddress || '');
        if (u.searchParams.get('k') === key) {
          res.writeHead(302, { Location: p === '/' ? '/app/index.html?web=1' : p, 'Set-Cookie': `sck=${key}; Max-Age=31536000; Path=/; SameSite=Lax` });
          return res.end();
        }
        const ok = (req.headers.cookie || '').split(/;\s*/).includes('sck=' + key) || req.headers['x-sc-key'] === key; // Header: Android-App „Vom PC laden“
        if (!ok && !local) { res.writeHead(403, { 'Content-Type': 'text/html; charset=utf-8' }); return res.end('<meta name=viewport content="width=device-width"><body style="font:16px system-ui;padding:30px;background:#111;color:#eee">Bitte den Link mit Schlüssel aus Snap Chronik am PC öffnen (QR-Code).'); }
        if (p === '/') { res.writeHead(302, { Location: '/app/index.html?web=1' }); return res.end(); }
        if (p.startsWith('/app/')) {
          const f = path.normalize(path.join(api.rendererDir, p.slice(5)));
          if (!f.startsWith(api.rendererDir)) { res.writeHead(403); return res.end(); }
          return sendFile(req, res, f);
        }
        if (p === '/api/libraries') { const l = api.libraries().map(({ id, name, count }) => ({ id, name, count })); res.writeHead(200, { 'Content-Type': TYPES['.json'] }); return res.end(JSON.stringify(l)); }
        let m = p.match(/^\/api\/(index|snap|favs)\/([a-z0-9]+)$/);
        if (m) { const data = await api[m[1]](m[2]); res.writeHead(200, { 'Content-Type': TYPES['.json'], 'Cache-Control': 'no-cache' }); return res.end(JSON.stringify(data || null)); }
        m = p.match(/^\/(m|t)\/([a-z0-9]+)\/(.+)$/);
        if (m) {
          const lib = api.libraries().find((l) => l.id === m[2]);
          if (!lib) { res.writeHead(404); return res.end(); }
          const baseDir = m[1] === 'm' ? lib.root : api.thumbDir(lib.id);
          const f = path.normalize(path.join(baseDir, m[3]));
          if (!f.startsWith(path.normalize(baseDir) + path.sep)) { res.writeHead(403); return res.end(); }
          return sendFile(req, res, f);
        }
        res.writeHead(404); res.end('404');
      } catch (e) { try { res.writeHead(500); res.end('Fehler'); } catch { /* */ } }
    });
    server.on('error', reject);
    server.listen(port, '0.0.0.0', () => {
      const links = lanAddresses().map((a) => `http://${a.ip}:${port}/?k=${key}`);
      resolve({ server, port, links });
    });
  });
}
const newKey = () => crypto.randomBytes(9).toString('base64url').toLowerCase().replace(/[^a-z0-9]/g, '').slice(0, 12).padEnd(12, 'x');

module.exports = { startPhoneServer, lanAddresses, newKey, sendFile, TYPES };
