// Snap Chronik – gemeinsamer Kern (ohne Node-/DOM-Abhängigkeiten, läuft in Main, Renderer und Tests).
// Die Android-App bildet dieselbe Logik in Kotlin nach (core/Core.kt) – Änderungen hier dort spiegeln.
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory();
  else root.SCCore = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';
  const MON_DE = ['Januar', 'Februar', 'März', 'April', 'Mai', 'Juni', 'Juli', 'August', 'September', 'Oktober', 'November', 'Dezember'];
  const MON_EN = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  const MON_SHORT = ['Jan.', 'Feb.', 'März', 'Apr.', 'Mai', 'Juni', 'Juli', 'Aug.', 'Sept.', 'Okt.', 'Nov.', 'Dez.'];
  const MON_KEYS = { jan: 1, feb: 2, mär: 3, mae: 3, mar: 3, mrz: 3, apr: 4, mai: 5, may: 5, jun: 6, jul: 7, aug: 8, sep: 9, okt: 10, oct: 10, nov: 11, dez: 12, dec: 12 };
  const pad = (n) => String(n).padStart(2, '0');
  const MIN_YEAR = 1995;

  function monthFromWord(w) {
    if (!w) return null;
    const k = w.toLowerCase().replace(/\./g, '');
    return MON_KEYS[k.slice(0, 3)] || MON_KEYS[k.slice(0, 4)] || null;
  }
  function validDate(y, m, d) {
    const dt = new Date(Date.UTC(y, m - 1, d));
    return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d;
  }
  /** Zeitraum aus einem Ordnernamen wie „Affenberg (3. Aug. 2017)“, „(14.–22. Mai 2017)“, „(21.07.2015)“, „Ganze Erinnerungen 2019“.
   *  Liefert {from:'YYYY-MM-DD', to:'YYYY-MM-DD'} oder null. ctxYear füllt fehlende Jahre. */
  function parseFolderRange(name, ctxYear) {
    const s = String(name || '').replace(/[   ]/g, ' ');
    const pts = [];
    let m;
    const reNum = /(\d{1,2})\.(\d{1,2})\.(\d{4})/g;
    while ((m = reNum.exec(s))) pts.push({ pos: m.index, y: +m[3], mo: +m[2], d: +m[1] });
    const reWord = /(\d{1,2})\.\s*([A-Za-zÄäÖöÜü]+)\.?,?(?:\s+(\d{4}))?/g;
    while ((m = reWord.exec(s))) { const mo = monthFromWord(m[2]); if (mo) pts.push({ pos: m.index, y: m[3] ? +m[3] : null, mo, d: +m[1] }); }
    const reDash = /(?:^|[^\d.])(\d{1,2})\.\s*[–-]/g;
    while ((m = reDash.exec(s))) pts.push({ pos: m.index + m[0].indexOf(m[1]), y: null, mo: null, d: +m[1] });
    const reMonYear = /\(([A-Za-zÄäÖöÜü]+)\.?\s+(\d{4})\)/g;
    while ((m = reMonYear.exec(s))) { const mo = monthFromWord(m[1]); if (mo) pts.push({ pos: m.index, y: +m[2], mo, d: 0 }); }
    pts.sort((a, b) => a.pos - b.pos);
    const years = (s.match(/(?<!\d)(?:19|20)\d{2}(?!\d)/g) || []).map(Number).filter((y) => y >= MIN_YEAR);
    if (!pts.length) {
      if (!years.length) return null;
      return { from: `${Math.min(...years)}-01-01`, to: `${Math.max(...years)}-12-31` };
    }
    // fehlende Monate/Jahre von rechts nach links auffüllen
    let nm = null, ny = null;
    for (let i = pts.length - 1; i >= 0; i--) { const p = pts[i]; p.mo = p.mo || nm; p.y = p.y || ny; nm = p.mo; ny = p.y; }
    const out = [];
    for (const p of pts) {
      const y = p.y || ctxYear; if (!y || !p.mo) continue;
      if (p.d === 0) { out.push(`${y}-${pad(p.mo)}-01`); out.push(`${y}-${pad(p.mo)}-${pad(new Date(Date.UTC(y, p.mo, 0)).getUTCDate())}`); }
      else if (validDate(y, p.mo, p.d)) out.push(`${y}-${pad(p.mo)}-${pad(p.d)}`);
    }
    if (!out.length) return null;
    out.sort();
    return { from: out[0], to: out[out.length - 1] };
  }

  /** Datum aus Dateinamen: IMG_20170803_142233, Screenshot_2019-01-02-10-11-12, 2020-01-31_14-23-05_ab12cd34, WhatsApp IMG-20170803-WA0001, Unix-ms. */
  function dateFromFilename(name) {
    const n = String(name || '');
    const full = n.match(/(19\d{2}|20[0-3]\d)[-_.]?([01]\d)[-_.]?([0-3]\d)[-_ T.]?([0-2]\d)[-_.:]?([0-5]\d)[-_.:]?([0-5]\d)/);
    if (full && validDate(+full[1], +full[2], +full[3]) && +full[4] < 24) return `${full[1]}-${full[2]}-${full[3]} ${full[4]}:${full[5]}:${full[6]}`;
    const d = n.match(/(19\d{2}|20[0-3]\d)[-_.]?([01]\d)[-_.]?([0-3]\d)/);
    if (d && validDate(+d[1], +d[2], +d[3]) && +d[1] >= MIN_YEAR) return `${d[1]}-${d[2]}-${d[3]} 12:00:00`;
    const ms = n.match(/(?<!\d)(1[3-7]\d{11})(?!\d)/);
    if (ms) { const t = new Date(+ms[1]); return `${t.getFullYear()}-${pad(t.getMonth() + 1)}-${pad(t.getDate())} ${pad(t.getHours())}:${pad(t.getMinutes())}:${pad(t.getSeconds())}`; }
    return null;
  }

  /** Snapchat-Dateinamen erkennen.
   *  Original-Export: 2020-01-31_<uuid>-main.mp4 / -overlay.png
   *  Snap-Chronik-/Memories-Sortierung: 2020-01-31_14-23-05_<8 Zeichen>.mp4 */
  function snapName(name) {
    let m = String(name).match(/^(\d{4}-\d{2}-\d{2})_([0-9A-Fa-f]{8}-[0-9A-Fa-f-]{27,})-(main|overlay)\.(\w+)$/);
    if (m) return { day: m[1], mid: m[2].toLowerCase(), key: m[2].slice(0, 8).toLowerCase(), kind: m[3] };
    m = String(name).match(/^(\d{4}-\d{2}-\d{2})_(\d{2})-(\d{2})-(\d{2})_([0-9a-f]{8})\.(\w+)$/i);
    if (m) return { day: m[1], key: m[5].toLowerCase(), kind: 'main', time: `${m[2]}:${m[3]}:${m[4]}` };
    return null;
  }

  /** Eintrag aus memories_history.json → {key, mid, date (lokal 'YYYY-MM-DD HH:MM:SS'), type, lat, lon} */
  function snapHistoryEntry(e) {
    const link = e['Download Link'] || e['Media Download Url'] || '';
    const mm = link.match(/mid=([0-9A-Fa-f-]+)/);
    if (!mm) return null;
    const mid = mm[1].toLowerCase();
    const utc = new Date(String(e.Date).replace(' UTC', 'Z').replace(' ', 'T'));
    if (isNaN(utc)) return null;
    const loc = String(e.Location || '').match(/(-?\d+\.\d+),\s*(-?\d+\.\d+)/);
    const lat = loc ? +loc[1] : null, lon = loc ? +loc[2] : null;
    return { mid, key: mid.slice(0, 8), utc: utc.toISOString(), type: e['Media Type'] === 'Video' ? 'v' : 'p', lat: lat || lon ? lat : null, lon: lat || lon ? lon : null };
  }

  const GENERIC = /^(google ?fotos export|goolge fotos export|google photos|ganze bilder sammlung|ganze sammlung|ganze bilder und fotos|ganze rest bilder|fotos \(|neue fotos|pictures|bilder$|pic$|upload|100andro|dcim|camera|kamera|img-\d{4}|übertragen|photoorganizer|rest|reste|aussortieren|abchecken|duplikate|\d{4} bilder|iphone|music|dokumente|img mit datum|img ?-? ?\d{0,4}$|bilder ohne datum|win$|\d{2}$|\d{4}$|\d{4}_\d{2}_\d{2}$|memories|videos|sticker|thumbs|snapchat export|snapchat$|snapchat bilder$|fotos$|photos$|bilder$|images$|pictures$|screenshots?$|whatsapp( images| bilder)?$|telegram|downloads?$|desktop$|onedrive|dropbox$|icloud|\d{4}-\d{2} )/i;
  const CHECK = /^(datum passt nicht|falsches datum|wrong date)/i;
  const isGenericFolder = (name) => GENERIC.test(String(name || '').trim());
  const isCheckFolder = (name) => CHECK.test(String(name || '').trim());

  /** Prüft das Datum eines Eintrags gegen die Ordnernamen (vom Wurzelordner abwärts).
   *  Rückgabe: 'ok' | 'none' (kein Datum) | 'folder' (Datum passt nicht zum Ordner) | 'flagged' (Ordner „Datum passt nicht…“) */
  function checkDate(dateStr, src, folders) {
    if (folders.some(isCheckFolder)) return { status: 'flagged' };
    if (!dateStr || src === 'mtime' || src === 'folder') { let r0 = null; for (const f of folders) { const r = parseFolderRange(f); if (r) r0 = r; } return r0 ? { status: 'none', range: r0 } : { status: 'none' }; }
    const year = +dateStr.slice(0, 4);
    let range = null;
    for (const f of folders) { const r = parseFolderRange(f, year); if (r) range = r; }
    if (!range) return { status: 'ok' };
    const day = dateStr.slice(0, 10);
    const lo = shiftDay(range.from, -3), hi = shiftDay(range.to, 3);
    return day >= lo && day <= hi ? { status: 'ok', range } : { status: 'folder', range };
  }
  function shiftDay(day, n) { const d = new Date(day + 'T00:00:00Z'); d.setUTCDate(d.getUTCDate() + n); return d.toISOString().slice(0, 10); }

  function fmtRange(a, b) {
    const A = a.split('-').map(Number), Bv = b.split('-').map(Number);
    const s = (x, withYear) => `${x[2]}. ${MON_SHORT[x[1] - 1]}${withYear ? ' ' + x[0] : ''}`;
    if (a === b) return s(A, true);
    if (A[0] === Bv[0] && A[1] === Bv[1]) return `${A[2]}.–${Bv[2]}. ${MON_SHORT[A[1] - 1]} ${A[0]}`;
    if (A[0] === Bv[0]) return `${s(A, false)} – ${s(Bv, true)}`;
    return `${s(A, true)} – ${s(Bv, true)}`;
  }

  /** Ziel beim „Sortiert kopieren“: 2020/2020-01 Januar/2020-01-31_14-23-05_<name>.<ext> */
  function sortedTarget(dateStr, fileName, lang) {
    const y = dateStr.slice(0, 4), mo = +dateStr.slice(5, 7);
    const months = lang === 'de' ? MON_DE : MON_EN;
    const stamp = dateStr.slice(0, 10) + '_' + dateStr.slice(11, 19).replace(/:/g, '-');
    const sn = snapName(fileName);
    const ext = (fileName.match(/\.[^.]+$/) || [''])[0].toLowerCase();
    let base = fileName.replace(/\.[^.]+$/, '');
    if (sn) base = sn.key;
    else if (base.startsWith(dateStr.slice(0, 10))) base = base.slice(10).replace(/^[_ -]+/, '') || 'foto';
    base = base.replace(/[<>:"/\\|?*]/g, '').slice(0, 60);
    return `${y}/${y}-${pad(mo)} ${months[mo - 1]}/${stamp}_${base}${ext}`;
  }

  /** Suche: „2020“, „Januar 2020“, „31.01.2020“, „01.2020“, „video“, „foto“, „sticker“, „ort“, „favorit“, sonst Ordner/Datei. */
  function matchQuery(item, q, lang) {
    q = String(q || '').trim().toLowerCase();
    if (!q) return true;
    let m = q.match(/^(\d{1,2})\.(\d{1,2})\.(\d{4})$/);
    if (m) return item.day === `${m[3]}-${pad(m[2])}-${pad(m[1])}`;
    m = q.match(/^(\d{1,2})\.(\d{4})$/);
    if (m) return item.day.startsWith(`${m[2]}-${pad(m[1])}`);
    const mo = (item.day ? +item.day.slice(5, 7) : 0);
    const hay = [item.day, item.day && (MON_DE[mo - 1] + ' ' + item.day.slice(0, 4)), item.day && (MON_EN[mo - 1] + ' ' + item.day.slice(0, 4)),
      item.t === 'v' ? 'video' : 'foto bild photo picture', item.o ? 'sticker text overlay' : '', item.lat != null ? 'ort gps location' : '', item.fav ? 'favorit favorite' : '',
      item.album || '', item.rel || ''].join(' ').toLowerCase();
    return q.split(/\s+/).every((w) => hay.includes(w));
  }

  function groupByDay(items) {
    const map = new Map();
    for (const it of items) { const k = it.day || 'ohne'; let a = map.get(k); if (!a) map.set(k, (a = [])); a.push(it); }
    return [...map.entries()];
  }

  // ---------- Skins & Käufe ----------
  /** Welche Pakete sind freigeschaltet? owned = Liste gekaufter Produkt-IDs (Play: premium_unlock, premium_abo, pack_retro, pack_neon;
   *  Microsoft Store: mc_lifetime, mc_premium_monat, mc_premium_jahr, mc_pack_retro, mc_pack_neon). Premium enthält Neon, nicht Retro/Natur. pack_alle/mc_pack_alle = Retro + Neon + Natur. */
  const PACK_OF = { premium_unlock: ['premium'], premium_abo: ['premium'], mc_lifetime: ['premium'], mc_premium_monat: ['premium'], mc_premium_jahr: ['premium'],
    pack_retro: ['retro'], mc_pack_retro: ['retro'], pack_neon: ['neon'], mc_pack_neon: ['neon'], pack_natur: ['natur'], mc_pack_natur: ['natur'],
    pack_alle: ['retro', 'neon', 'natur'], mc_pack_alle: ['retro', 'neon', 'natur'] };
  function entitlements(owned) {
    const packs = new Set(['free']);
    for (const t of owned || []) for (const p of PACK_OF[t] || []) packs.add(p);
    if (packs.has('premium')) packs.add('neon');
    return { premium: packs.has('premium'), packs: [...packs] };
  }
  const canUseSkin = (skin, ent) => !!skin && (skin.pack === 'free' || ent.packs.includes(skin.pack));
  function effectiveSkin(cfg, chosenId, ent, systemDark, previewId) {
    const by = Object.fromEntries(cfg.skins.map((s) => [s.id, s]));
    if (previewId && by[previewId]) return by[previewId];
    const c = by[chosenId];
    if (!c) return by[systemDark ? cfg.defaultDark : cfg.defaultLight];
    if (!canUseSkin(c, ent)) return by[c.light ? cfg.defaultLight : cfg.defaultDark];
    return c;
  }
  const FREE_LIBRARIES = 1;
  const PREMIUM_FEATURES = ['social', 'libraries', 'wrapped', 'repair', 'sortcopy', 'duplicates', 'statsCharts', 'phone', 'accent', 'slideshowPro', 'seasonal', 'frame', 'compare'];
  const allowed = (feature, ent) => ent.premium || !PREMIUM_FEATURES.includes(feature);

  // ---------- 1.1.0 ----------
  /** Saison-Skin (Premium): Dez–Feb Winter, Mär–Mai Frühling, Jun–Aug Sonnenuntergang, Sep–Nov Herbst (Natur-Paket, sonst Sand). */
  function seasonalSkinId(cfg, month, ent) {
    const s = cfg.seasonal || {};
    const key = [12, 1, 2].includes(month) ? 'winter' : month <= 5 ? 'spring' : month <= 8 ? 'summer' : 'autumn';
    const id = s[key];
    const skin = cfg.skins.find((k) => k.id === id);
    if (skin && canUseSkin(skin, ent)) return id;
    return key === 'autumn' ? s.autumnFallback : id;
  }
  /** Monatskalender, Woche ab Montag. counts = { 'YYYY-MM-DD': n }. Liefert Wochen mit 7 Zellen { day, d, n } oder null. */
  function calendarMonth(y, m, counts) {
    const first = new Date(Date.UTC(y, m - 1, 1));
    const lead = (first.getUTCDay() + 6) % 7;
    const len = new Date(Date.UTC(y, m, 0)).getUTCDate();
    const cells = Array(lead).fill(null);
    for (let d = 1; d <= len; d++) { const day = `${y}-${pad(m)}-${pad(d)}`; cells.push({ day, d, n: (counts && counts[day]) || 0 }); }
    while (cells.length % 7) cells.push(null);
    const weeks = []; for (let i = 0; i < cells.length; i += 7) weeks.push(cells.slice(i, i + 7));
    return weeks;
  }
  /** Stufe 0–4 für die Wärmefarbe im Kalender (relativ zum vollsten Tag). */
  const heatLevel = (n, max) => (n <= 0 || max <= 0 ? 0 : Math.min(4, 1 + Math.floor((n / max) * 3.999)));
  /** „Damals & heute“ (Premium): dieselbe Kalenderwoche in allen Jahren, neuestes zuerst. */
  function sameWeekYears(days, refDay) {
    const doy = (s) => { const t = Date.UTC(+s.slice(0, 4), +s.slice(5, 7) - 1, +s.slice(8, 10)); return Math.floor((t - Date.UTC(+s.slice(0, 4), 0, 1)) / 864e5); };
    const r = doy(refDay), out = {};
    for (const d of days) { const diff = Math.abs(doy(d) - r); if (diff <= 3 || diff >= 362) (out[d.slice(0, 4)] ||= []).push(d); }
    return Object.keys(out).sort().reverse().map((y) => [y, out[y].sort()]);
  }
  /** Layout-Klasse wie Android: compact < 600, medium < 840, expanded ab 840 (Breite in dp/px); Querformat, wenn breiter als hoch. */
  const layoutClass = (w, h) => ({ size: w < 600 ? 'compact' : w < 840 ? 'medium' : 'expanded', landscape: w > h });

  // ---------- 1.2.0 ----------
  /** Instagram-/Facebook-Export: Schlüssel aus den letzten zwei Pfadteilen ("ordner/datei.jpg"), klein. */
  const metaKey = (p) => String(p || '').replace(/\\/g, '/').split('/').filter(Boolean).slice(-2).join('/').toLowerCase();
  /** Ist diese JSON-Datei Teil eines Instagram- oder Facebook-Exports? Liefert 'insta' | 'fb' | null. */
  function metaPlatform(rel) {
    const r = String(rel || '').toLowerCase().replace(/\\/g, '/');
    if (!r.endsWith('.json') && !r.endsWith('.html')) return null;
    if (r.endsWith('.html') && /(^|\/)(connections|ads_information|security_and_login_information|preferences|personal_information|logged_information|apps_and_websites_off_of_\w+)\//.test(r)) return null;
    if (/(^|\/)(your_instagram_activity|instagram|media\/stories|content\/(stories|posts|reels))/.test(r) || /(^|\/)(stories|posts_\d+|reels)\.json$/.test(r) && /instagram|content\//.test(r)) return 'insta';
    if (/(^|\/)(your_facebook_activity|facebook|photos_and_videos|posts\/(album|your_posts)|your_posts)/.test(r)) return 'fb';
    return null;
  }
  /** Sammelt aus beliebigem JSON alle Objekte mit uri + creation_timestamp (Instagram und Facebook nutzen dieses Schema). */
  function metaEntries(json, platform) {
    const out = [];
    const walk = (o, depth) => {
      if (!o || typeof o !== 'object' || depth > 12) return;
      if (Array.isArray(o)) { for (const x of o) walk(x, depth + 1); return; }
      if (typeof o.uri === 'string' && typeof o.creation_timestamp === 'number' && !/^https?:/i.test(o.uri)) {
        let lat = null, lon = null;
        const ex = o.media_metadata && (o.media_metadata.photo_metadata || o.media_metadata.video_metadata);
        for (const e of (ex && ex.exif_data) || []) { if (typeof e.latitude === 'number' && typeof e.longitude === 'number' && (e.latitude || e.longitude)) { lat = e.latitude; lon = e.longitude; } }
        let taken = null; for (const e of (ex && ex.exif_data) || []) if (typeof e.date_time_original === 'string') taken = e.date_time_original;
        out.push({ key: metaKey(o.uri), ts: o.creation_timestamp, lat, lon, platform, taken });
      }
      for (const k in o) if (o[k] && typeof o[k] === 'object') walk(o[k], depth + 1);
    };
    walk(json, 0);
    return out;
  }
  /** Karten-Pins: Punkte (x, y in Pixeln) in Zellen der Größe cell zusammenfassen. Liefert [{x, y, idx:[…]}], größte zuerst. */
  function clusterPins(points, cell) {
    const g = new Map();
    for (const p of points) { const k = Math.floor(p.x / cell) + ':' + Math.floor(p.y / cell); let c = g.get(k); if (!c) g.set(k, (c = { sx: 0, sy: 0, idx: [] })); c.sx += p.x; c.sy += p.y; c.idx.push(p.i); }
    return [...g.values()].map((c) => ({ x: c.sx / c.idx.length, y: c.sy / c.idx.length, idx: c.idx })).sort((a, b) => b.idx.length - a.idx.length);
  }
  /** Monatsmarken für die Scroll-Leiste: [{ym:'2024-05', i: Index des ersten Tages}], neueste zuerst (wie der Feed). */
  function monthMarks(days) { const out = []; let last = ''; days.forEach((d, i) => { const ym = d.slice(0, 7); if (ym !== last) { out.push({ ym, i }); last = ym; } }); return out; }

  // ---------- 1.2.0: Instagram-/Facebook-Export im HTML-Format ----------
  const MON_IDX = { jan: 1, feb: 2, 'mär': 3, 'märz': 3, mrz: 3, mar: 3, apr: 4, mai: 5, may: 5, jun: 6, juni: 6, jul: 7, juli: 7, aug: 8, sep: 9, sept: 9, okt: 10, oct: 10, nov: 11, dez: 12, dec: 12 };
  /** Datum wie im Meta-Export: "Dez. 24, 2025 6:13 pm", "Nov. 21, 2025 11:51:57 pm", "Dec 24, 2025, 6:13 PM". Liefert Millisekunden (Ortszeit) oder null. */
  function parseMetaDate(s) {
    const m = String(s || '').match(/([A-Za-zÄÖÜäöü]{3,5})\.? (\d{1,2}),? (\d{4}),? (\d{1,2}):(\d{2})(?::(\d{2}))?\s*([ap]\.?m\.?)?/i);
    if (!m) return null;
    const mo = MON_IDX[m[1].toLowerCase()]; if (!mo) return null;
    let h = +m[4]; const ap = m[7] && m[7][0].toLowerCase();
    if (ap === 'p' && h < 12) h += 12; if (ap === 'a' && h === 12) h = 0;
    const d = new Date(+m[3], mo - 1, +m[2], h, +m[5], +(m[6] || 0));
    return isNaN(d) ? null : d.getTime();
  }
  const decodeHtml = (s) => String(s).replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCodePoint(parseInt(n, 16))).replace(/&#(\d+);/g, (_, n) => String.fromCodePoint(+n))
    .replace(/&quot;/g, '"').replace(/&#039;|&apos;/g, "'").replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&');
  const MEDIA_RE = /\.(jpe?g|png|webp|heic|gif|mp4|mov|m4v|webm|3gp)$/i;
  const isDateText = (s) => parseMetaDate(s) != null && s.length < 60;
  /** Zerlegt eine Seite des Meta-Exports in Einträge (Instagram: div.pam, Facebook: section._a6-g). */
  function htmlBlocks(html) {
    const s = String(html || ''); let i = s.indexOf('<main'); if (i < 0) i = s.indexOf('<body'); const body = i < 0 ? s : s.slice(i);
    const parts = body.split(/(?=<div class="pam |<section class="_a6-g")/);
    const out = [];
    for (const p of parts) {
      if (!/^<(div class="pam |section class="_a6-g")/.test(p)) continue;
      const h2 = p.match(/<h2[^>]*>([\s\S]*?)<\/h2>/);
      const title = h2 ? decodeHtml(h2[1].replace(/<[^>]+>/g, '')).trim() : '';
      const texts = p.replace(/<(script|style)[\s\S]*?<\/\1>/g, '').split(/<[^>]+>/).map((x) => decodeHtml(x).trim()).filter(Boolean);
      const media = []; const links = [];
      for (const m of p.matchAll(/(?:src|href)="([^"]+)"/g)) { const u = decodeHtml(m[1]); if (/^https?:/i.test(u)) { if (!links.includes(u)) links.push(u); } else if (!/^(data:|#)/.test(u) && MEDIA_RE.test(u) && !media.includes(u)) media.push(u); }
      let date = null; for (const tx of texts) if (isDateText(tx) && !/aktualisiert|updated/i.test(tx)) date = parseMetaDate(tx);
      if (date == null) for (const tx of texts) if (isDateText(tx)) { date = parseMetaDate(tx); break; }
      let lat = null, lon = null;
      texts.forEach((tx, k) => { const v = parseFloat(texts[k + 1]); if (isNaN(v)) return; if (/^(Breitengrad|Latitude)$/i.test(tx)) lat = v; if (/^(Längengrad|Longitude)$/i.test(tx)) lon = v; });
      if (lat === 0 && lon === 0) lat = lon = null;
      const body2 = texts.filter((tx) => tx !== title && !isDateText(tx) && !/^https?:\/\//.test(tx));
      out.push({ title, texts: body2, date, media, links, lat, lon });
    }
    return out;
  }
  /** Medien-Einträge (Datum, Ort) aus einer HTML-Seite des Exports – gleiches Format wie metaEntries. */
  function metaHtmlEntries(html, platform) {
    const out = [];
    for (const b of htmlBlocks(html)) { if (b.date == null) continue; for (const u of b.media) out.push({ key: metaKey(u), ts: Math.round(b.date / 1000), lat: b.lat, lon: b.lon, platform, taken: null, title: b.title || (b.texts[0] || '') }); }
    return out;
  }
  /** Person aus einem Eintrag (Follower, Freund …): Name und Datum. Instagram-Konten ohne Überschrift stehen als Linktext da. */
  function personOf(b) {
    let n = b.title || b.texts[0] || '';
    if (!n) { const l = b.links.find((u) => /instagram\.com\//.test(u)); if (l) n = l.replace(/\/+$/, '').split('/').pop(); }
    return n ? { n, t: b.date } : null;
  }
  const peopleOf = (html) => htmlBlocks(html).map(personOf).filter(Boolean);
  /** JSON-Variante: Instagram string_list_data / Facebook friends_v2 usw. → [{n, t}] */
  function peopleOfJson(j) {
    const out = []; const walk = (o, d) => {
      if (!o || typeof o !== 'object' || d > 6) return;
      if (Array.isArray(o)) { for (const x of o) walk(x, d + 1); return; }
      if (Array.isArray(o.string_list_data) && o.string_list_data.length) { const s = o.string_list_data[0]; const n = o.title || s.value || String(s.href || '').replace(/\/+$/, '').split('/').pop(); if (n) out.push({ n, t: s.timestamp ? s.timestamp * 1000 : null }); return; }
      if (typeof o.name === 'string' && (typeof o.timestamp === 'number' || Object.keys(o).length <= 3)) { out.push({ n: o.name, t: o.timestamp ? o.timestamp * 1000 : null }); return; }
      for (const k in o) if (o[k] && typeof o[k] === 'object') walk(o[k], d + 1);
    }; walk(j, 0); return out;
  }
  /** Welche Liste ist diese Datei? Liefert z. B. 'followers', 'following', 'friends' oder null. */
  function socialKind(rel) {
    const r = String(rel || '').toLowerCase().replace(/\\/g, '/'); const f = r.split('/').pop().replace(/\.(html|json)$/, '');
    if (/connections\/followers_and_following\//.test(r)) {
      if (/^followers(_\d+)?$/.test(f)) return 'followers'; if (f === 'following') return 'following';
      if (f === 'recently_unfollowed_profiles' || f === 'recently_unfollowed_accounts') return 'unfollowedByMe'; if (f === 'close_friends') return 'closeFriends';
      if (f === 'blocked_profiles' || f === 'blocked_accounts') return 'blocked'; if (f === 'pending_follow_requests') return 'pending'; if (f === 'recent_follow_requests') return 'requests';
      return null;
    }
    if (/connections\/friends\//.test(r) || /\/friends\//.test(r) && /facebook|friends_and_followers/.test(r)) {
      if (f === 'your_friends' || f === 'friends') return 'friends'; if (f === 'removed_friends') return 'removedFriends';
      if (f === 'sent_friend_requests') return 'sentRequests'; if (f === 'received_friend_requests') return 'receivedRequests'; if (f === 'rejected_friend_requests') return 'rejectedRequests';
      return null;
    }
    if (/connections\/followers\//.test(r)) { if (f === 'people_who_followed_you') return 'followers'; if (/^who_you('|’)?ve_followed$/.test(f)) return 'following'; }
    return null;
  }

  // ---------- 1.3.0: Ordner-Abgleich und Sortierung ----------
  /** known: Map rel → {size, mt} aus dem bisherigen Index; files: [{rel, size, mt}] aus dem Ordner.
   *  Liefert, welche Dateien unverändert sind (wiederverwenden), welche neu/geändert sind (neu lesen) und welche fehlen.
   *  Alte Indizes ohne mt: gleiche Größe gilt als unverändert. */
  function planSync(known, files) {
    const keep = [], todo = [], seen = new Set();
    for (const f of files) {
      seen.add(f.rel); const k = known.get(f.rel);
      if (k && k.size === f.size && (!k.mt || Math.abs(k.mt - f.mt) < 2000)) keep.push(f); else todo.push(f);
    }
    const gone = []; for (const rel of known.keys()) if (!seen.has(rel)) gone.push(rel);
    return { keep, todo, gone, same: todo.length === 0 && gone.length === 0 };
  }
  /** Sortierung: 'new' (Standard), 'old', 'name', 'size'. Datum → Gruppen je Tag, Name/Größe → eine Gruppe '*'. */

  // 1.4.1: Ordner ausblenden und Ordner-Baum (wie Picasa) – Pfade relativ zur Bibliothek, immer mit „/“
  function normFolder(p) { return String(p || '').replace(/\\/g, '/').split('/').filter((x) => x && x !== '.').join('/'); }
  function dirOf(rel) { const n = normFolder(rel); const i = n.lastIndexOf('/'); return i < 0 ? '' : n.slice(0, i); }
  function inFolder(rel, folder) { const f = normFolder(folder); if (!f) return true; const d = dirOf(rel); return d === f || d.startsWith(f + '/'); }
  function isHidden(rel, hidden) { return (hidden || []).some((f) => normFolder(f) && inFolder(rel, f)); }
  function folderTree(items) {
    const root = { path: '', name: '', count: 0, kids: new Map() };
    for (const m of items || []) {
      const d = dirOf(m.rel); if (!d) { root.count++; continue; }
      let n = root; let acc = '';
      for (const part of d.split('/')) { acc = acc ? acc + '/' + part : part; if (!n.kids.has(part)) n.kids.set(part, { path: acc, name: part, count: 0, kids: new Map() }); n = n.kids.get(part); n.count++; }
    }
    const conv = (n) => [...n.kids.values()].sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true, sensitivity: 'base' })).map((k) => ({ path: k.path, name: k.name, count: k.count, children: conv(k) }));
    return conv(root);
  }
  function visibleFolders(tree, open) {
    const out = []; const walk = (ns, depth) => { for (const n of ns) { out.push({ node: n, depth }); if (n.children.length && open.has(n.path)) walk(n.children, depth + 1); } };
    walk(tree || [], 0); return out;
  }
  function sortAndGroup(items, sort) {
    const a = items.slice();
    if (sort === 'old') { a.sort((x, y) => (x.d < y.d ? -1 : x.d > y.d ? 1 : 0)); return groupByDay(a); }
    if (sort === 'name') { const n = (x) => String(x.rel || '').split('/').pop().toLowerCase(); a.sort((x, y) => n(x).localeCompare(n(y), undefined, { numeric: true })); return [['*', a]]; }
    if (sort === 'size') { a.sort((x, y) => (y.size || 0) - (x.size || 0)); return [['*', a]]; }
    a.sort((x, y) => (x.d < y.d ? 1 : x.d > y.d ? -1 : 0)); return groupByDay(a);
  }
  /** Bereich zwischen zwei Elementen einer Liste (für Umschalt+Klick). */
  function rangeIds(list, fromId, toId) {
    const i = list.findIndex((m) => m.id === fromId), j = list.findIndex((m) => m.id === toId);
    if (i < 0 || j < 0) return toId ? [toId] : [];
    const [p, q] = i < j ? [i, j] : [j, i]; return list.slice(p, q + 1).map((m) => m.id);
  }
  /** Vergleich zweier Listen (Namen): wer neu ist und wer fehlt. */
  function socialDiff(prev, cur) {
    const a = new Set((prev || []).map((x) => String(x).toLowerCase())), b = new Set((cur || []).map((x) => String(x).toLowerCase()));
    return { added: (cur || []).filter((x) => !a.has(String(x).toLowerCase())), removed: (prev || []).filter((x) => !b.has(String(x).toLowerCase())) };
  }
  /** Liste als CSV (Semikolon, für Excel). */
  const toCsv = (rows) => rows.map((r) => r.map((c) => { const s = c == null ? '' : String(c); return /[";\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s; }).join(';')).join('\r\n');

  return { MON_DE, MON_EN, MON_SHORT, pad, parseFolderRange, dateFromFilename, snapName, snapHistoryEntry, isGenericFolder, isCheckFolder, checkDate, fmtRange, sortedTarget, matchQuery, groupByDay, entitlements, canUseSkin, effectiveSkin, FREE_LIBRARIES, PREMIUM_FEATURES, allowed, shiftDay, seasonalSkinId, calendarMonth, heatLevel, sameWeekYears, layoutClass, metaKey, metaPlatform, metaEntries, clusterPins, monthMarks, parseMetaDate, decodeHtml, htmlBlocks, metaHtmlEntries, personOf, peopleOf, peopleOfJson, socialKind, socialDiff, toCsv, planSync, sortAndGroup, rangeIds, normFolder, dirOf, inFolder, isHidden, folderTree, visibleFolders };
});
