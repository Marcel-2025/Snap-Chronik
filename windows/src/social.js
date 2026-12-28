// 1.2.0: Instagram-, Facebook- und Snapchat-Export komplett auslesen (Follower, Freunde, Nachrichten, alle Datenseiten).
// Liest nur – an den Export-Dateien wird nichts verändert.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const core = require('./core');

const MSG_DIRS = new Set(['inbox', 'archived_threads', 'e2ee_cutover', 'message_requests', 'filtered_threads']);
const exists = (p) => { try { return fs.statSync(p).isDirectory(); } catch { return false; } };
const rel = (root, f) => path.relative(root, f).split(path.sep).join('/');

/** Exporte im Bibliotheksordner finden (Ordner selbst oder bis zu zwei Ebenen darunter). */
async function findExports(root, snapDataDir) {
  const out = [];
  const check = (dir) => {
    if (exists(path.join(dir, 'your_instagram_activity')) || (exists(path.join(dir, 'connections')) && /instagram/i.test(dir))) out.push({ platform: 'insta', dir });
    else if (exists(path.join(dir, 'your_facebook_activity')) || (exists(path.join(dir, 'connections')) && /facebook/i.test(dir))) out.push({ platform: 'fb', dir });
  };
  check(root);
  if (!out.length) {
    const sub = async (dir, depth) => {
      let ents = []; try { ents = await fsp.readdir(dir, { withFileTypes: true }); } catch { return; }
      for (const e of ents) if (e.isDirectory() && !e.name.startsWith('.')) { const p = path.join(dir, e.name); const n = out.length; check(p); if (out.length === n && depth < 2) await sub(p, depth + 1); }
    };
    await sub(root, 1);
  }
  if (snapDataDir) out.push({ platform: 'snap', dir: path.join(root, ...snapDataDir.split('/').filter(Boolean)) });
  return out;
}

async function listFiles(dir, skip) {
  const out = []; const st = [dir];
  while (st.length) {
    const d = st.pop(); let ents = []; try { ents = await fsp.readdir(d, { withFileTypes: true }); } catch { continue; }
    for (const e of ents) { const p = path.join(d, e.name); if (e.isDirectory()) { if (!skip(p, e.name)) st.push(p); } else if (/\.(html|json)$/i.test(e.name)) out.push(p); }
  }
  return out.sort();
}
const titleOf = (html, fallback) => { const m = html.match(/<h1[^>]*>([\s\S]*?)<\/h1>/) || html.match(/<title>([\s\S]*?)<\/title>/); return m ? core.decodeHtml(m[1].replace(/<[^>]+>/g, '')).trim() : fallback; };
const nice = (f) => f.replace(/\.(html|json)$/i, '').replace(/_\d+$/, '').replace(/_/g, ' ');
/** Größtes Array in einer JSON-Datei (für Zählung und Tabellenansicht). */
function biggestArray(j) {
  let best = null; const walk = (o, d) => { if (!o || typeof o !== 'object' || d > 5) return; if (Array.isArray(o)) { if (!best || o.length > best.length) best = o; for (const x of o.slice(0, 50)) walk(x, d + 1); return; } for (const k in o) walk(o[k], d + 1); };
  walk(j, 0); return best || [];
}
function flatRow(o) {
  if (o == null || typeof o !== 'object') return { title: String(o), texts: [], date: null };
  const texts = []; let title = ''; let date = null;
  const walk = (x, pre, d) => {
    if (d > 4 || x == null) return;
    if (typeof x !== 'object') {
      const s = String(x); const k = pre.replace(/^\./, '');
      if (/timestamp/i.test(k) && typeof x === 'number' && x > 1e8) { date = x > 1e12 ? x : x * 1000; return; }
      if (/^(date|created|creation timestamp|date added|timestamp)$/i.test(k) && !date) { const t = Date.parse(s.replace(' UTC', 'Z').replace(' ', 'T')); if (!isNaN(t)) { date = t; return; } }
      if (!title && /^(title|name|value|display name|username)$/i.test(k)) title = s; else texts.push((k ? k + ': ' : '') + s);
      return;
    }
    if (Array.isArray(x)) { x.slice(0, 20).forEach((y) => walk(y, pre, d + 1)); return; }
    for (const k in x) walk(x[k], k, d + 1);
  };
  walk(o, '', 0);
  return { title, texts: texts.slice(0, 12), date };
}

/** Zusammenfassung eines Exports. */
async function summarize(exp, root) {
  const dir = exp.dir;
  const res = { platform: exp.platform, dir: rel(root, dir) || '.', owner: '', exportedAt: null, people: {}, sections: [], threads: [], counts: {} };
  const m = path.basename(dir).match(/(\d{4})-(\d{2})-(\d{2})|(\d{2})\.(\d{2})\.(\d{4})/);
  if (m) res.exportedAt = m[1] ? Date.UTC(+m[1], +m[2] - 1, +m[3]) : Date.UTC(+m[6], +m[5] - 1, +m[4]);
  if (exp.platform === 'snap') return summarizeSnap(res, dir);
  const files = await listFiles(dir, (p, n) => MSG_DIRS.has(n) && /messages$/i.test(path.dirname(p)));
  let maxDate = 0;
  for (const f of files) {
    const r = rel(dir, f); let st; try { st = await fsp.stat(f); } catch { continue; } if (st.size > 60 * 1024 * 1024) continue;
    let txt; try { txt = await fsp.readFile(f, 'utf8'); } catch { continue; }
    let n = 0, title = nice(path.basename(f)), people = null;
    if (/\.html$/i.test(f)) {
      if (/start_here|index\.html$/i.test(f)) continue;
      const bl = core.htmlBlocks(txt); n = bl.length; title = titleOf(txt, title);
      for (const b of bl) if (b.date && b.date > maxDate && b.date < Date.now() + 864e5) maxDate = b.date;
      const kind = core.socialKind(r); if (kind) people = { kind, list: bl.map(core.personOf).filter(Boolean) };
      if (!res.owner) { const o = txt.match(/<aside[^>]*>\s*(?:Von|By)\s+(.+?)\s+(?:am|on)\s+<time/); if (o) res.owner = core.decodeHtml(o[1]); }
    } else {
      let j; try { j = JSON.parse(txt); } catch { continue; }
      n = biggestArray(j).length;
      const kind = core.socialKind(r); if (kind) people = { kind, list: core.peopleOfJson(j) };
    }
    if (people) (res.people[people.kind] ||= []).push(...people.list);
    res.sections.push({ rel: r, cat: r.split('/')[0], title, n });
  }
  // Nachrichten: jeder Unterordner ist ein Chat
  const msgRoots = [];
  const stack = [dir];
  while (stack.length) {
    const d = stack.pop(); let ents = []; try { ents = await fsp.readdir(d, { withFileTypes: true }); } catch { continue; }
    for (const e of ents) if (e.isDirectory()) { const p = path.join(d, e.name); if (MSG_DIRS.has(e.name) && /messages$/i.test(d)) msgRoots.push(p); else if (!/^(media|photos|videos|files)$/i.test(e.name) && rel(dir, p).split('/').length < 4) stack.push(p); }
  }
  const senders = new Map();
  for (const mr of msgRoots) {
    let ts = []; try { ts = await fsp.readdir(mr, { withFileTypes: true }); } catch { continue; }
    for (const t of ts) {
      if (!t.isDirectory()) continue;
      const td = path.join(mr, t.name); let fl = []; try { fl = (await fsp.readdir(td)).filter((x) => /^message_\d+\.(html|json)$/i.test(x)); } catch { continue; }
      let n = 0, first = null, last = null, title = '', media = 0; const who = new Set();
      for (const x of fl) {
        let txt; try { txt = await fsp.readFile(path.join(td, x), 'utf8'); } catch { continue; }
        if (/\.json$/i.test(x)) { try { const j = JSON.parse(txt); title ||= core.decodeHtml(j.title || ''); for (const mm of j.messages || []) { n++; const tt = mm.timestamp_ms; if (tt) { first = first == null ? tt : Math.min(first, tt); last = last == null ? tt : Math.max(last, tt); } if (mm.sender_name) who.add(mm.sender_name); if (mm.photos || mm.videos) media++; } } catch { /* */ } continue; }
        title ||= titleOf(txt, t.name);
        for (const b of core.htmlBlocks(txt)) { n++; if (b.title) who.add(b.title); if (b.media.length) media++; if (b.date) { first = first == null ? b.date : Math.min(first, b.date); last = last == null ? b.date : Math.max(last, b.date); } }
      }
      if (!n) continue;
      for (const w of who) senders.set(w, (senders.get(w) || 0) + 1);
      res.threads.push({ id: rel(dir, td), title: title || t.name, n, first, last, media, box: path.basename(mr) });
    }
  }
  res.threads.sort((a, b) => (b.last || 0) - (a.last || 0));
  if (!res.owner) { const d0 = path.basename(dir).match(/^(?:instagram|facebook)-(.+?)-\d{2,4}[-.]/i); if (d0) res.owner = d0[1]; }
  if (senders.size) { const top = [...senders.entries()].sort((a, b) => b[1] - a[1])[0]; if (top[1] >= Math.max(2, res.threads.length * 0.6)) res.me = top[0]; if (!res.owner) res.owner = top[0]; }
  if (!res.exportedAt && maxDate) res.exportedAt = maxDate;
  for (const k in res.people) { const seen = new Set(); res.people[k] = res.people[k].filter((p) => { const key = p.n.toLowerCase() + '|' + (p.t || ''); if (seen.has(key)) return false; seen.add(key); return true; }); }
  const sec = (re) => res.sections.filter((s) => re.test(s.rel)).reduce((a, s) => a + s.n, 0);
  res.counts = {
    messages: res.threads.reduce((a, t) => a + t.n, 0), chats: res.threads.length,
    likes: sec(/likes\/(liked_posts|liked_comments)|reactions/i), comments: sec(/comments\/(post_comments|reels_comments|comments)/i),
    posts: sec(/media\/posts|your_posts|posts\/your_photos/i), stories: sec(/media\/stories/i),
    searches: sec(/search/i), logins: sec(/login_activity|logins_and_logouts|account_activity/i),
    advertisers: sec(/advertisers_using_your_activity/i), adTopics: sec(/ad_preferences|ads_interests|other_categories_used_to_reach_you/i),
  };
  return res;
}

async function summarizeSnap(res, dir) {
  const files = await listFiles(dir, () => false);
  const R = async (n) => { try { return JSON.parse(await fsp.readFile(path.join(dir, n), 'utf8')); } catch { return null; } };
  for (const f of files) {
    if (!/\.json$/i.test(f)) continue; let j; try { j = JSON.parse(await fsp.readFile(f, 'utf8')); } catch { continue; }
    const arr = biggestArray(j); res.sections.push({ rel: rel(dir, f), cat: 'snapchat', title: nice(path.basename(f)), n: arr.length });
  }
  const fr = (await R('friends.json')) || {};
  const nm = (l) => (l || []).map((x) => ({ n: x.Username || x['Display Name'] || '', t: Date.parse(String(x['Creation Timestamp'] || '').replace(' UTC', 'Z').replace(' ', 'T')) || null, d: x['Display Name'] || '' })).filter((x) => x.n);
  res.people = { friends: nm(fr.Friends), removedFriends: nm(fr['Deleted Friends']), blocked: nm(fr['Blocked Users']), sentRequests: nm(fr['Friend Requests Sent']), pending: nm(fr['Pending Requests']) };
  const acc = (await R('account.json')) || {}; const bi = acc['Basic Information'] || {};
  res.owner = bi.Username || bi.Name || '';
  const chats = (await R('chat_history.json')) || {};
  for (const [u, msgs] of Object.entries(chats)) { if (!Array.isArray(msgs)) continue; const ts = msgs.map((x) => Date.parse(String(x.Created || '').replace(' UTC', 'Z').replace(' ', 'T'))).filter((x) => !isNaN(x)); res.threads.push({ id: 'snap:' + u, title: u, n: msgs.length, first: ts.length ? Math.min(...ts) : null, last: ts.length ? Math.max(...ts) : null, media: msgs.filter((x) => x['Media Type'] && x['Media Type'] !== 'TEXT').length, box: 'chat' }); }
  res.threads.sort((a, b) => (b.last || 0) - (a.last || 0));
  const sec = (re) => res.sections.filter((s) => re.test(s.rel)).reduce((a, s) => a + s.n, 0);
  res.counts = { messages: res.threads.reduce((a, t) => a + t.n, 0), chats: res.threads.length, snaps: sec(/snap_history/), stories: sec(/story_history/), searches: sec(/search/), logins: sec(/account_history/), locations: sec(/location_history/) };
  return res;
}

/** Einträge einer Datenseite (für die Ansicht „Alle Daten“). */
async function section(dir, r, limit = 3000) {
  const f = path.join(dir, ...r.split('/')); const txt = await fsp.readFile(f, 'utf8');
  if (/\.json$/i.test(f)) { const arr = biggestArray(JSON.parse(txt)); return { total: arr.length, rows: arr.slice(0, limit).map(flatRow) }; }
  const bl = core.htmlBlocks(txt); return { total: bl.length, rows: bl.slice(0, limit).map((b) => ({ title: b.title, texts: b.texts.slice(0, 12), date: b.date, links: b.links.slice(0, 3), media: b.media.slice(0, 4) })) };
}

/** Alle Nachrichten eines Chats, älteste zuerst. */
async function thread(dir, id) {
  if (id.startsWith('snap:')) {
    const chats = JSON.parse(await fsp.readFile(path.join(dir, 'chat_history.json'), 'utf8')); const u = id.slice(5);
    return (chats[u] || []).map((m) => ({ from: m.IsSender ? '' : m.From, me: !!m.IsSender, text: m.Content || '', t: Date.parse(String(m.Created || '').replace(' UTC', 'Z').replace(' ', 'T')) || null, media: m['Media Type'] && m['Media Type'] !== 'TEXT' ? [m['Media Type']] : [] })).sort((a, b) => (a.t || 0) - (b.t || 0));
  }
  const td = path.join(dir, ...id.split('/')); const out = [];
  for (const x of (await fsp.readdir(td)).filter((y) => /^message_\d+\.(html|json)$/i.test(y))) {
    const txt = await fsp.readFile(path.join(td, x), 'utf8');
    if (/\.json$/i.test(x)) { for (const m of JSON.parse(txt).messages || []) out.push({ from: core.decodeHtml(m.sender_name || ''), text: core.decodeHtml(m.content || ''), t: m.timestamp_ms || null, media: [...(m.photos || []), ...(m.videos || [])].map((p) => p.uri) }); continue; }
    for (const b of core.htmlBlocks(txt)) out.push({ from: b.title, text: b.texts.join('\n'), t: b.date, media: b.media.map((u) => u) });
  }
  return out.sort((a, b) => (a.t || 0) - (b.t || 0));
}

module.exports = { findExports, summarize, section, thread };
