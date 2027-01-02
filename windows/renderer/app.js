/* Snap Chronik – Oberfläche (Desktop, Handy-Ansicht, Demo) */
'use strict';
const A = window.SCApi, C = window.SCCore;
const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const nf = (n) => Number(n || 0).toLocaleString(getLocale());
const wdShort = () => [1, 2, 3, 4, 5, 6, 7].map((d) => { const x = new Date(2024, 0, d).toLocaleDateString(getLocale(), { weekday: 'short' }).replace('.', ''); return x.charAt(0).toLocaleUpperCase() + x.slice(1, 3); });
const WD = () => [0, 1, 2, 3, 4, 5, 6].map((d) => new Date(2024, 0, 7 + d).toLocaleDateString(getLocale(), { weekday: 'long' }));
const MON = () => { const l = getLocale(); if (MON._l !== l) { MON._l = l; MON._v = [...Array(12)].map((_, m) => { const s = new Date(2024, m, 1).toLocaleDateString(l, { month: 'long' }); return s.charAt(0).toLocaleUpperCase(l) + s.slice(1); }); } return MON._v; };
const fmtDay = (d) => { const [y, m, da] = d.split('-').map(Number); const x = new Date(y, m - 1, da); return x.toLocaleDateString(getLocale(), { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }); };
const fmtTime = (it) => it.d.slice(11, 16);
const toast = (txt) => { document.querySelectorAll('.toast').forEach((x) => x.remove()); const e = document.createElement('div'); e.className = 'toast'; e.textContent = txt; document.body.appendChild(e); setTimeout(() => e.remove(), 2800); };
const I = {
  vol: 'M3 9v6h4l5 5V4L7 9H3zm13.5 3A4.5 4.5 0 0 0 14 8v8a4.5 4.5 0 0 0 2.5-4zM14 3.2v2.1a7 7 0 0 1 0 13.4v2.1a9 9 0 0 0 0-17.6z', mute: 'M16.5 12A4.5 4.5 0 0 0 14 8v2.2l2.5 2.5V12zM19 12c0 .9-.2 1.8-.5 2.6l1.5 1.5A9 9 0 0 0 14 3.2v2.1a7 7 0 0 1 5 6.7zM4.3 3 3 4.3 7.7 9H3v6h4l5 5v-6.7l4.3 4.3c-.7.5-1.4.9-2.3 1.2v2.1a9 9 0 0 0 3.7-1.8l2 2 1.3-1.3L4.3 3zM12 4 9.9 6.1 12 8.2V4z', pin: 'M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z', loc: 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm8.9 3A9 9 0 0 0 13 3.1V1h-2v2.1A9 9 0 0 0 3.1 11H1v2h2.1a9 9 0 0 0 7.9 7.9V23h2v-2.1a9 9 0 0 0 7.9-7.9H23v-2h-2.1zM12 19a7 7 0 1 1 0-14 7 7 0 0 1 0 14z',
  cal: 'M19 4h-1V2h-2v2H8V2H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 16H5V9h14zM7 11h5v5H7z', frame: 'M21 3H3v18h18zm-2 16H5V5h14zm-4.5-7L11 16.5l-2.5-3L5 18h14z',
  feed: 'M3 5h8v8H3zm10 0h8v6h-8zM3 15h8v4H3zm10-2h8v6h-8z', favs: 'M12 21l-1.5-1.3C5.4 15.1 2 12 2 8.3A5.3 5.3 0 0 1 7.5 3 5.9 5.9 0 0 1 12 5a5.9 5.9 0 0 1 4.5-2A5.3 5.3 0 0 1 22 8.3c0 3.7-3.4 6.8-8.5 11.4z', back: 'M12 2a10 10 0 1 0 10 10h-2a8 8 0 1 1-8-8v3l4-4-4-4zm-1 6v5l4 2 .8-1.5-3.3-1.7V8z', chron: 'M7 2v2H4v18h16V4h-3V2h-2v2H9V2zm-1 7h12v11H6zm2 2v3h3v-3z',
  map: 'M12 2a7 7 0 0 0-7 7c0 5 7 13 7 13s7-8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6a2.5 2.5 0 0 1 0 5.5z', albums: 'M4 6H2v14a2 2 0 0 0 2 2h14v-2H4zm16-4H8a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zm-1 9l-2.5-3-3.5 4.5L10.5 13 8 16h12z',
  check: 'M19 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm-9 14l-5-5 1.4-1.4 3.6 3.6 7.6-7.6L19 8z', stats: 'M4 20V10h3v10zm6.5 0V4h3v16zm6.5 0v-7h3v7z',
  social: 'M16 11a3 3 0 1 0-3-3 3 3 0 0 0 3 3zm-8 0a3 3 0 1 0-3-3 3 3 0 0 0 3 3zm0 2c-2.3 0-7 1.2-7 3.5V19h14v-2.5C15 14.2 10.3 13 8 13zm8 0c-.3 0-.6 0-1 .1a4.2 4.2 0 0 1 2 3.4V19h6v-2.5c0-2.3-4.7-3.5-7-3.5z',
  snap: 'M20 2H4a2 2 0 0 0-2 2v18l4-4h14a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zM6 9h12v2H6zm8 5H6v-2h8zm4-6H6V6h12z',
  shop: 'M7 18a2 2 0 1 0 2 2 2 2 0 0 0-2-2zm10 0a2 2 0 1 0 2 2 2 2 0 0 0-2-2zM7.2 14.8h9.9a2 2 0 0 0 1.8-1.1L22 7H5.2L4.3 5H1v2h2l3.6 7.6L5.2 17H19v-2H7.4z', settings: 'M19.4 13a7.5 7.5 0 0 0 0-2l2.1-1.6-2-3.5-2.5 1a7 7 0 0 0-1.7-1L15 3h-4l-.4 2.7a7 7 0 0 0-1.7 1l-2.5-1-2 3.5L6.6 11a7.5 7.5 0 0 0 0 2l-2.1 1.6 2 3.5 2.5-1a7 7 0 0 0 1.7 1L11 21h4l.4-2.7a7 7 0 0 0 1.7-1l2.5 1 2-3.5zM13 15.5a3.5 3.5 0 1 1 3.5-3.5 3.5 3.5 0 0 1-3.5 3.5z',
  play: 'M8 5v14l11-7z', shuffle: 'M14 4l3 3-3 3V8h-2.6L9 11.4 7.6 10 10.6 7H14zm0 16v-2h-3.4l-3-3L9 13.6 11.4 16H14v-2l3 3zM4 7h2.2l1.4 1.4L6.2 9H4zm0 8h2.2l1.4 1.4L6.2 17H4z', phone: 'M16 1H8a3 3 0 0 0-3 3v16a3 3 0 0 0 3 3h8a3 3 0 0 0 3-3V4a3 3 0 0 0-3-3zm-4 21a1.5 1.5 0 1 1 1.5-1.5A1.5 1.5 0 0 1 12 22zm5-4H7V4h10z',
  refresh: 'M17.7 6.3A8 8 0 1 0 19.7 14h-2.1a6 6 0 1 1-1.4-6.2L13 11h7V4z', heart: 'M12 21l-1.5-1.3C5.4 15.1 2 12 2 8.3A5.3 5.3 0 0 1 7.5 3 5.9 5.9 0 0 1 12 5a5.9 5.9 0 0 1 4.5-2A5.3 5.3 0 0 1 22 8.3c0 3.7-3.4 6.8-8.5 11.4z',
  info: 'M11 17h2v-6h-2zm1-15a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm0 18a8 8 0 1 1 8-8 8 8 0 0 1-8 8zm-1-11h2V7h-2z', close: 'M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z', folder: 'M10 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-8z',
  sticker: 'M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm-3.5 6A1.5 1.5 0 1 1 7 9.5 1.5 1.5 0 0 1 8.5 8zm7 0A1.5 1.5 0 1 1 14 9.5 1.5 1.5 0 0 1 15.5 8zM12 17.5A5.5 5.5 0 0 1 6.9 14h10.2a5.5 5.5 0 0 1-5.1 3.5z', open: 'M19 19H5V5h7V3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7h-2zM14 3v2h3.6l-9.8 9.8 1.4 1.4L19 6.4V10h2V3z',
};
const vids = (n) => `${nf(n)} ${n === 1 ? 'Video' : 'Videos'}`;
const svg = (k) => `<svg viewBox="0 0 24 24"><path d="${I[k]}"/></svg>`;

const S = { info: {}, settings: {}, skins: { skins: [] }, ent: { premium: false, packs: ['free'] }, store: {}, libs: [], lib: null, index: null, items: [], list: [], days: [], favs: new Set(), filt: { types: new Set(), q: '', album: null, ualbum: null, src: null, folder: null }, hidden: [], ftree: false, fopen: new Set(), view: 'feed', preview: null, sel: new Set(), selecting: false, selAnchor: null, sort: 'new', albums: [], fresh: new Set() };

// ---------------- Start ----------------
async function init() {
  S.info = await A.info(); S.settings = (await A.settings()) || {};
  // Gerätesprache/-land: Windows-Gebietsschema (Electron), sonst Browser
  const dl = (S.info.locale || navigator.language || 'en').slice(0, 2).toLowerCase(); const devLang = SC_LANGS.some((x) => x[0] === dl) ? dl : 'en';
  const devCc = (S.info.country || ((S.info.locale || navigator.language || '').match(/-([A-Za-z]{2})$/) || [])[1] || '').toUpperCase();
  S.devCountry = devCc;
  setLang(S.settings.lang || devLang, S.settings.country || (S.settings.lang ? null : fitCountry(devLang, devCc)));
  S.skins = (await A.skins()) || { skins: [] };
  await refreshStore(true);
  applySkin(); applyLook();
  buildChrome();
  S.libs = (await A.libs()) || [];
  A.onProgress(onProgress); A.onLibChanged(onLibChanged);
  S.sort = ['new', 'old', 'name', 'size'].includes(S.settings.sort) ? S.settings.sort : 'new';
  window.addEventListener('focus', () => { if (S.lib && S.lib !== A.DEMO_ID && S.settings.autoSync !== false) { clearTimeout(S._ft); S._ft = setTimeout(() => A.syncLib(S.lib), 300); } });
  bindKeys();
  if (A.mode === 'demo') return openLib(A.DEMO_ID);
  // 1.4.0: Sprache & Land einmal wählen (auch nach dem Update), danach ggf. die Einführung
  if (!S.settings.langChosen && A.mode === 'native') await langPicker(true);
  if (!S.libs.length) { if (A.mode === 'native') showWelcome(); return renderEmpty(); }
  const want = S.libs.find((l) => l.id === S.settings.lastLib) || S.libs[0];
  await openLib(want.id);
  if (A.mode === 'native' && want && !want.count) scanLib(want.id);
}
async function refreshStore(silent) {
  try { S.store = (await A.storeState()) || {}; } catch { S.store = {}; }
  S.ent = S.store.ent || C.entitlements(S.store.owned || []);
  if (S.info.dev) S.ent = C.entitlements(['mc_lifetime', 'mc_pack_alle']);
  if (A.mode === 'native' && window.SCQuestUI) SCQuestUI.countLaunch();
  if (!silent) { applySkin(); buildChrome(); renderView(); }
}
const premium = () => S.ent.premium;

// ---------------- Design ----------------
function applySkin() {
  const chosen = S.settings.seasonal && C.allowed('seasonal', S.ent) ? C.seasonalSkinId(S.skins, new Date().getMonth() + 1, S.ent) : S.settings.skin;
  const sk = C.effectiveSkin(S.skins, chosen, S.ent, S.info.systemDark !== false, S.preview && S.preview.id);
  if (!sk) return;
  const r = document.documentElement.style;
  for (const k of ['bg', 'panel', 'panel2', 'line', 'fg', 'muted', 'acc', 'onAcc', 'acc2']) r.setProperty('--' + k, sk[k]);
  if (premium() && S.settings.accent && !S.preview) r.setProperty('--acc', S.settings.accent);
  document.body.classList.remove('fx-grain', 'fx-frame', 'fx-glow'); if (sk.fx && sk.fx !== 'none') document.body.classList.add('fx-' + sk.fx);
  const tc = document.querySelector('meta[name=theme-color]'); if (tc) tc.content = sk.acc;
  S.skin = sk;
}
function applyLook() {
  // 1.4.6: „Kompakt“ = kleine Kacheln
  const sz = S.settings.compact ? 84 : [120, 160, 200, 270][S.settings.tile != null ? S.settings.tile : 2];
  if (innerWidth > 820) document.documentElement.style.setProperty('--tile', sz + 'px'); else document.documentElement.style.setProperty('--tile', S.settings.compact ? '64px' : '104px');
  document.documentElement.style.setProperty('--tr', S.settings.square ? '0px' : '6px');
  document.body.classList.remove('fill-tiles'); // 1.4.6: immer das ganze Bild, keine Ausschnitte
  document.body.classList.toggle('reduce', !!S.settings.reduce || matchMedia('(prefers-reduced-motion: reduce)').matches);
  const tm = S.settings.touch || 'auto';
  document.body.classList.toggle('touch', tm === 'on' || (tm === 'auto' && matchMedia('(pointer: coarse)').matches));
}
async function setSetting(p) { S.settings = { ...S.settings, ...(await A.saveSettings(p)) }; }

// ---------------- Rahmen ----------------
const VIEWS = [['feed', 'Fotos'], ['favs', 'Favoriten'], ['cal', 'Kalender'], ['back', 'Rückblick'], ['chron', 'Chronik'], ['map', 'Karte'], ['albums', 'Alben'], ['check', 'Prüfen'], ['stats', 'Statistik'], ['snap', 'Snapchat-Daten'], ['social', 'Social-Daten'], ['shop', 'Shop'], ['settings', 'Einstellungen']];
function buildChrome() {
  $('#q').placeholder = t('Suchen: 2020, Januar 2020, 31.01.2020, Video, Ordner …');
  const srcs = new Set((S.index ? S.index.items : []).map((m) => m.src)); const SRC = [['snap', 'Snapchat'], ['insta', 'Instagram'], ['fb', 'Facebook']].filter(([k]) => srcs.has(k));
  const anyF = S.filt.types.size || S.filt.orient || S.filt.src || S.filt.album || S.filt.ualbum || S.filt.folder || S.filt.q || S.sort !== 'new';
  const hasFolders = (S.index && (S.index._all || S.index.items) || []).some((m) => m.rel && m.rel.includes('/'));
  $('#chips').innerHTML = `<span class="chip reelchip" data-act="reels">▶ ${t('Snap-Feed')}</span>` + (A.mode === 'native' ? `<span class="chip privchip" data-act="privopen">🔒 ${t('Privat')}</span>` : '') + [['p', 'Fotos'], ['v', 'Videos'], ['o', 'mit Sticker'], ['g', 'mit Ort'], ['f', 'Favoriten']].map(([k, l]) => `<span class="chip${S.filt.types.has(k) ? ' on' : ''}" data-act="chip" data-f="${k}">${t(l)}</span>`).join('')
    + `<span class="chip${S.filt.orient === 'h' ? ' on' : ''}" data-act="orient" data-o="h">${t('Hochformat')}</span><span class="chip${S.filt.orient === 'q' ? ' on' : ''}" data-act="orient" data-o="q">${t('Querformat')}</span>`
    + `<span class="chip${S.settings.timeline !== false ? ' on' : ''}" data-act="sw" data-k="timeline">📅 ${t('Zeitleiste')}</span><span class="chip${S.settings.compact ? ' on' : ''}" data-act="sw" data-k="compact">${t('Kompakt')}</span>`
    + (SRC.length > 0 ? SRC.map(([k, l]) => `<span class="chip${S.filt.src === k ? ' on' : ''}" data-act="srcchip" data-k="${k}">${l}</span>`).join('') : '')
    + (hasFolders ? `<span class="chip folderchip${S.ftree || S.filt.folder ? ' on' : ''}" data-act="ftree" title="${t('Ordner durchsuchen')}">📁 ${S.filt.folder ? esc(S.filt.folder.split('/').pop()) : t('Ordner')}${S.hidden.length ? ` <small>· ${t('{0} ausgeblendet', nf(S.hidden.length))}</small>` : ''}</span>` : '')
    + `<span class="chip sortchip${S.sort !== 'new' ? ' on' : ''}" data-act="sortmenu" title="${t('Sortierung')}">⇅ ${sortLabel(S.sort)}</span>`
    + (anyF ? `<span class="chip ghost" data-act="resetfilter">✕ ${t('Filter zurücksetzen')}</span>` : '');
  const web = A.mode === 'web';
  let h = '';
  for (const [v, l] of VIEWS) {
    if (v === 'snap' && !(S.index && S.index.snap)) continue;
    if (web && (v === 'shop' || v === 'check' || v === 'social')) continue;
    h += `<button data-act="view" data-v="${v}" class="${S.view === v ? 'on' : ''}">${svg(v)}<span>${t(l)}</span>${(v === 'stats' || v === 'social') && !premium() ? '<i class="pro">PRO</i>' : ''}</button>`;
  }
  if (A.mode === 'native') h += `<button data-act="privopen" class="navpriv" id="navpriv"><span class="pvico">🔒</span><span>${t('Privat')}</span></button>`;
  if (A.mode === 'native' && window.SCQuest) h += `<button data-act="quest" class="navpriv" id="navquest"><span class="pvico">🏆</span><span>${t('Teilen & Belohnungen')}</span><i class="qnav">${SCQuest.RANKS[SCQuest.rankIndex(SCQuest.norm(S.settings.quest).xp)][1]}</i></button>`;
  h += `<button class="moreapps-nav" data-act="moreapps"><span class="ma-ico">✨</span><span><b>${t('Mehr Apps von Flondy Dev.')}</b><small>${t('PC Apps im Microsoft Store')}</small></span></button>`;
  h += `<div class="sec">${t('Bibliothek')}</div><div class="stat" id="st1"></div><div class="stat" id="st2"></div><div class="stat" id="st3"></div><div class="sec">${t('Werkzeuge')}</div>`;
  h += `<button class="tool" data-act="reels">${svg('play')}<span>${t('Snap-Feed')}</span></button>`;
  h += `<button class="tool" data-act="slideshow">${svg('play')}<span>${t('Diashow starten')}</span></button><button class="tool" data-act="random">${svg('shuffle')}<span>${t('Zufällige Erinnerung')}</span></button><button class="tool" data-act="frame">${svg('frame')}<span>${t('Bilderrahmen')}</span>${premium() ? '' : '<i class="pro">PRO</i>'}</button>`;
  if (A.mode === 'native') h += `<button class="tool" data-act="privopen"><span class="pvico">🔒</span><span>${t('Privater Bereich')}</span></button>`;
  { const n = window.SCTrash ? SCTrash.count() : 0; h += `<button class="tool" data-act="trash"><span class="pvico">🗑</span><span>${t('Papierkorb')}</span>${n ? `<i class="pro">${nf(n)}</i>` : ''}</button>`; }
  if (A.mode === 'native') h += `<button class="tool" data-act="storage"><span class="pvico">💾</span><span>${t('Speicherplatz')}</span></button><button class="tool" data-act="guide"><span class="pvico">💡</span><span>${t('Was kann Snap Chronik?')}</span></button>`;
  if (A.mode === 'native') h += `<button class="tool" data-act="phone">${svg('phone')}<span>${t('Aufs Handy')}</span>${premium() ? '' : '<i class="pro">PRO</i>'}</button><button class="tool" data-act="rescan">${svg('refresh')}<span>${t('Neu einlesen')}</span></button>`;
  $('#nav').innerHTML = h;
  $('#probadge').innerHTML = (S.info.testBuild ? '<span class="badge testb" title="Test-Version">TEST</span> ' : '') + (premium() ? '<span class="badge">PREMIUM</span>' : (web ? '' : `<span class="badge ghost" data-act="view" data-v="shop" style="cursor:pointer">${t('Premium')}</span>`));
  updStats();
}
function updStats() {
  const it = S.index ? S.index.items : [];
  const v = it.filter((x) => x.t === 'v').length;
  if ($('#st1')) { $('#st1').textContent = `${nf(S.list.length)} ${t('Elemente').replace('{0} ', '') || 'Elemente'}`; $('#st1').textContent = t('{0} Elemente', nf(S.list.length)); }
  if ($('#st2')) $('#st2').textContent = `${vids(v)} · ${nf(it.length - v)} ${t('Fotos')}`;
  if ($('#st3')) $('#st3').textContent = `${nf(it.filter((x) => x.lat != null).length)} ${t('mit Ort')} · ${nf(it.filter((x) => x.o).length)} ${t('mit Sticker')}`;
  const L = S.libs.find((l) => l.id === S.lib); $('#libname').textContent = S.lib === A.DEMO_ID ? 'Demo' : L ? L.name : '–';
  $('#libcount').textContent = S.index ? t('{0} Erinnerungen', nf(it.length)) : '';
}
function showView(v) {
  if (v === 'shop' && A.mode === 'web') return;
  if (S.view !== v && S.selecting) clearSel();
  S.view = v;
  $$('.view').forEach((e) => e.classList.toggle('on', e.id === 'v-' + v));
  document.body.classList.toggle('ftree-on', !!(S.ftree && v === 'feed'));
  $$('nav button[data-v]').forEach((b) => b.classList.toggle('on', b.dataset.v === v));
  renderView();
  if (window.SCGuideUI) SCGuideUI.onView(v);
}
function renderView() {
  const v = S.view;
  if (v === 'feed') return;
  ({ favs: renderFavs, cal: renderCal, back: renderBack, chron: renderChron, map: renderMap, albums: renderAlbums, check: renderCheck, stats: renderStats, snap: renderSnap, social: renderSocial, shop: renderShop, settings: renderSettings })[v]();
}

// ---------------- Bibliotheken ----------------
async function openLib(id) {
  S.lib = id; S.index = await A.index(id);
  if (!S.index || !S.index.items) S.index = { items: [], snap: null };
  for (const it of S.index.items) { it.day = it.day || it.d.slice(0, 10); it.dt = new Date(it.d.replace(' ', 'T')); }
  S.hidden = ((S.settings.hiddenFolders || {})[id] || []).slice(); S.priv = new Set(id === A.DEMO_ID ? [] : (S.settings.privItems || {})[id] || []); S.trash = new Map(id === A.DEMO_ID ? [] : Object.entries((S.settings.trashItems || {})[id] || {})); S.filt.folder = null; S.fopen = new Set(); splitHidden();
  S.favs = new Set((await A.favs(id)) || []);
  S.ratio = {}; try { S.ratio = (await A.ratios(id)) || {}; } catch { /* lernt beim Laden */ }
  for (const it of S.index._all) it.fav = S.favs.has(it.id);
  if (id !== A.DEMO_ID) setSetting({ lastLib: id });
  S.albums = (await A.albums(id)) || []; S.sel.clear(); S.selecting = false; S.fresh.clear(); renderSelBar();
  S.filt.album = null; S.filt.ualbum = null; S.filt.src = null; buildChrome(); applyFilter();
  showView(S.view === 'snap' && !S.index.snap ? 'feed' : S.view || 'feed');
  map.reset = true;
  prefetchThumbs(id);
  // 1.3.0: Ordner beobachten und gleich einmal abgleichen (zeigt neue Dateien ohne „Neu einlesen“)
  A.watchLib(id); if (id !== A.DEMO_ID && S.settings.autoSync !== false) setTimeout(() => S.lib === id && A.syncLib(id), 600);
  privHint();
}
// 1.2.0: Alle fehlenden Vorschaubilder im Hintergrund erzeugen und speichern – beim nächsten Öffnen ist alles sofort da
const pre = { lib: null, run: 0 };
async function prefetchThumbs(lib) {
  if (A.mode !== 'native' || lib === A.DEMO_ID) return;
  const token = ++pre.run; pre.lib = lib;
  let miss = []; try { miss = await A.thumbMissing(lib); } catch { return; }
  const total = miss.length; if (!total) return;
  // 1.4.1: zuerst, was gerade angezeigt wird (z. B. der gewählte Ordner), dann der Rest
  const pos = new Map((S.list || []).map((m, i) => [m.id, i])); miss.sort((a, b) => (pos.has(a) ? pos.get(a) : 1e9) - (pos.has(b) ? pos.get(b) : 1e9));
  let done = 0; const show = () => { const el = $('#thumbprog') || document.body.appendChild(Object.assign(document.createElement('div'), { id: 'thumbprog' })); el.textContent = `${t('Vorschaubilder')} ${nf(done)} / ${nf(total)}`; el.classList.toggle('on', done < total); };
  const byIdAll = new Map(S.index.items.map((m) => [m.id, m]));
  const mark = (id) => { const tl = $(`.tile[data-i="${id}"]`); if (tl && tl._l) { unloadTile(tl); loadTile(tl); } };
  show();
  for (let k = 0; k < miss.length; k += 24) {
    if (pre.run !== token || S.lib !== lib) return;
    while ((genRun > 0 || genQ.length) && pre.run === token) await new Promise((r) => setTimeout(r, 80));   // sichtbare Kacheln haben Vorrang
    const chunk = miss.slice(k, k + 24); let res = { ok: [], fail: chunk };
    try { res = await A.thumbNative(lib, chunk); } catch { /* Fallback unten */ }
    res.ok.forEach(mark); done += res.ok.length; show();
    // Fallback: im Fenster erzeugen (Canvas), 3 gleichzeitig
    const rest = res.fail.map((id) => byIdAll.get(id)).filter(Boolean);
    await pool3(rest, async (m) => { if (pre.run !== token) return; const u = await makeThumb(m); if (u) { await A.saveThumb(lib, m.id, u); mark(m.id); } done++; show(); });
    await new Promise((r) => setTimeout(r, 30));
  }
  done = total; show();
}
async function pool3(arr, fn) { let i = 0; await Promise.all([0, 1, 2].map(async () => { while (i < arr.length) { const x = arr[i++]; try { await fn(x); } catch { /* weiter */ } } })); }
function libMenu() {
  const old = $('.libsel .menu'); if (old) return old.remove();
  const m = document.createElement('div'); m.className = 'menu';
  let h = S.libs.map((l) => `<button data-act="lib" data-id="${l.id}" class="${l.id === S.lib ? 'on' : ''}">${svg('folder').replace('<svg', '<svg width="18" height="18" fill="currentColor"')}<span>${esc(l.name)}</span><small>${l.count != null ? nf(l.count) : '…'}</small></button>`).join('');
  if (A.mode === 'native') h += `<hr>${S.lib && S.lib !== A.DEMO_ID ? `<button data-act="libchange" data-id="${S.lib}">📁 ${t('Ordner wechseln')}</button><button data-act="libremove" data-id="${S.lib}">✕ ${t('Aus Snap Chronik entfernen')}</button>` : ''}<button data-act="addlib">＋ ${t('Ordner hinzufügen')}${!premium() && S.libs.length >= C.FREE_LIBRARIES ? ' <small>PRO</small>' : ''}</button><button data-act="demo">✨ ${t('Demo ansehen')}</button>`;
  if (A.mode === 'demo') h += `<button class="on">✨ Demo</button>`;
  m.innerHTML = h; $('.libsel').appendChild(m);
  setTimeout(() => document.addEventListener('click', function close(e) { if (!m.contains(e.target)) { m.remove(); document.removeEventListener('click', close); } }), 0);
}
async function addLibrary() {
  if (!premium() && S.libs.length >= C.FREE_LIBRARIES) return premiumNeeded('libraries');
  const root = await A.pickFolder(); if (!root) return;
  const lib = await A.addLib(root); if (lib && lib.error === 'premium') return premiumNeeded('libraries');
  S.libs = await A.libs(); $('.modal') && $('.modal').remove();
  await openLib(lib.id); scanLib(lib.id);
}
let scanModal = null;
async function scanLib(id) {
  scanModal = modal(`<h2>${t('Wird eingelesen …')}</h2><div class="ring spin" id="ring"><svg viewBox="0 0 120 120"><circle class="bgc" cx="60" cy="60" r="52"/><circle class="fgc" cx="60" cy="60" r="52" stroke-dasharray="327" stroke-dashoffset="250"/></svg><div class="pct" id="pct"></div></div><p class="muted" id="phase" style="text-align:center"></p><div class="ticker" id="ticker"></div><div class="row" style="justify-content:center;margin-top:14px"><button class="btn" data-act="stopjob">${t('Abbrechen')}</button></div>`, { noClose: true });
  const r = await A.scan(id);
  scanModal && scanModal.remove(); scanModal = null;
  if (r && r.ok) {
    S.libs = await A.libs(); await openLib(id); confetti(); if (window.SCQuestUI) setTimeout(() => SCQuestUI.successMoment(), 1500);
    const st = r.stats; toast(`${t('Fertig!')} ${nf(st.total)} · ${nf(st.photos)} ${t('Fotos')} · ${vids(st.videos)}${st.check ? ' · ' + nf(st.check) + ' ' + t('Prüfen') : ''}`);
  } else if (r && r.error) toast(r.error);
}
function onProgress(p) {
  if (p.job === 'scan' && scanModal) {
    const ring = $('#ring'); if (!ring) return;
    if (p.phase === 'walk') { $('#phase').textContent = t('Ordner werden durchsucht') + ` · ${nf(p.done)}`; return; }
    ring.classList.remove('spin'); const pct = p.total ? p.done / p.total : 0;
    $('.fgc', ring).style.strokeDashoffset = String(327 * (1 - pct)); $('#pct').textContent = Math.round(pct * 100) + '%';
    $('#phase').textContent = `${t('Datum wird gelesen')} · ${nf(p.done)} / ${nf(p.total)}`; if (p.current) $('#ticker').textContent = p.current;
  } else if (p.total) { const el = $('#jobprog'); if (el) el.textContent = `${nf(p.done)} / ${nf(p.total)}`; }
}
// 1.4.5: einmal zeigen, wo der private Bereich ist und wie er funktioniert
function privHint() {
  if (A.mode !== 'native' || S.lib === A.DEMO_ID || S.settings.privHintSeen || $('#privhint')) return;
  const e = document.createElement('div'); e.id = 'privhint'; e.className = 'privhint';
  e.innerHTML = `<span style="font-size:24px">🔒</span><div><b>${t('Privater Bereich')}</b><p>${t('Oben auf „🔒 Privat“ klicken. Hinein kommen Bilder per Rechtsklick (Auswahl) und „Privat“. Sie verschwinden dann aus Fotos und allen Ansichten, bleiben aber unverändert in ihrem Ordner auf dem PC.')}</p>
    <div class="row"><button class="btn pri" id="phopen">${t('Öffnen')}</button><button class="btn" id="phok">${t('Verstanden')}</button></div></div>`;
  document.body.appendChild(e);
  const done = () => { e.remove(); setSetting({ privHintSeen: true }); };
  $('#phok', e).onclick = done; $('#phopen', e).onclick = () => { done(); ACT.privopen(); };
}
function renderEmpty() { $('#feed').innerHTML = `<div class="empty"><div style="font-size:54px">📷</div><h2>${t('Willkommen bei Snap Chronik')}</h2><p>${t('Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto.')}</p>${A.mode === 'native' ? `<div class="row" style="justify-content:center"><button class="btn pri" data-act="addlib">${svg('folder')} ${t('Ordner hinzufügen')}</button><button class="btn" data-act="demo">✨ ${t('Demo ansehen')}</button></div>` : ''}</div>`; showView('feed'); }
function showWelcome() {
  const steps = [
    ['📷', t('Willkommen bei Snap Chronik'), t('Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto.')],
    ['🗂️', L(`Jeder Ordner`, `Any folder`), t('Snapchat-Export, Google-Fotos-Export, Dropbox oder Kamera-Ordner wählen')],
    ['✨', L(`Wieder erleben`, `Relive it`), L(`Chronik, „An diesem Tag“, Karte, Diashow und ein Datum-Prüfer für falsch einsortierte Bilder.`, `Timeline, on this day, map, slideshow and a date checker for wrong dates.`)],
    ['🔒', t('Privater Bereich'), t('Oben auf „🔒 Privat“ klicken. Hinein kommen Bilder per Rechtsklick (Auswahl) und „Privat“. Sie verschwinden dann aus Fotos und allen Ansichten, bleiben aber unverändert in ihrem Ordner auf dem PC.')],
  ];
  let k = 0;
  const m = modal('<div class="onb" id="onb"></div>');
  const draw = () => {
    const [ic, h, p] = steps[k];
    $('#onb').innerHTML = `<div class="ill">${ic}</div><h2 style="text-align:center">${h}</h2><p class="muted" style="text-align:center">${p}</p><div class="steps">${steps.map((_, i) => `<i class="${i === k ? 'on' : ''}"></i>`).join('')}</div><div class="row" style="justify-content:center">${k < steps.length - 1 ? `<button class="btn" data-act="demo">✨ ${t('Demo ansehen')}</button><button class="btn pri" id="onbnext">${t('Weiter')}</button>` : `<button class="btn" data-act="demo">✨ ${t('Demo ansehen')}</button><button class="btn pri" data-act="addlib">${svg('folder')} ${t('Ordner hinzufügen')}</button>`}</div>`;
    const n = $('#onbnext'); if (n) n.onclick = () => { k++; draw(); };
  };
  draw(); setSetting({ onboarded: true }); return m;
}

// ---------------- Feed ----------------
// 1.4.1: Ordner ausblenden (z. B. Bildschirmfotos) und Ordner-Baum wie bei Picasa
function splitHidden() {
  if (!S.index) return;
  const all = S.index._all || S.index.items; S.index._all = all;
  // 1.4.4: privater Bereich – nur in Snap Chronik ausgeblendet, die Datei bleibt unverändert im Ordner
  const pv = S.priv && S.priv.size ? S.priv : null;
  const tr = S.trash && S.trash.size ? S.trash : null;   // 1.6.0: Papierkorb
  S.index.items = S.hidden.length || pv || tr ? all.filter((m) => !(pv && pv.has(m.id)) && !(tr && tr.has(m.id)) && !C.isHidden(m.rel, S.hidden)) : all;
}
function saveHidden() {
  const hf = { ...(S.settings.hiddenFolders || {}) }; hf[S.lib] = S.hidden.slice(); setSetting({ hiddenFolders: hf });
  S.settings.hiddenFolders = hf;
  splitHidden();
  for (const id of [...S.sel]) { const m = byId.get(id); if (m && C.isHidden(m.rel, S.hidden)) S.sel.delete(id); }
  S.selecting = S.sel.size > 0; renderSelBar();
  buildChrome(); applyFilter(); renderFtree(); if (S.view !== 'feed') renderView();
}
function toggleHidden(p) { p = C.normFolder(p); if (!p) return; if (S.hidden.includes(p)) S.hidden = S.hidden.filter((x) => x !== p); else S.hidden.push(p); saveHidden(); }
function renderFtree() {
  let el = $('#ftree'); if (!el) { el = document.createElement('aside'); el.id = 'ftree'; $('main').appendChild(el); }
  document.body.classList.toggle('ftree-on', !!(S.ftree && S.view === 'feed'));
  if (!S.ftree) { el.innerHTML = ''; return; }
  const all = S.index ? S.index._all || S.index.items : [];
  const tree = C.folderTree(all); const rows = C.visibleFolders(tree, S.fopen);
  const row = (e) => {
    const n = e.node; const own = S.hidden.includes(n.path); const inh = !own && C.isHidden(n.path + '/x', S.hidden);
    return `<div class="ftrow${S.filt.folder === n.path ? ' on' : ''}${own || inh ? ' hid' : ''}" data-act="ftpick" data-p="${esc(n.path)}" style="padding-left:${8 + e.depth * 16}px" title="${esc(n.path)}">`
      + (n.children.length ? `<button class="ftx" data-act="ftopen" data-p="${esc(n.path)}" title="${t(S.fopen.has(n.path) ? 'Zuklappen' : 'Aufklappen')}">${S.fopen.has(n.path) ? '▾' : '▸'}</button>` : '<span class="ftx"></span>')
      + `<span class="ftn">📁 ${esc(n.name)}</span><small>${nf(n.count)}</small>`
      + (inh ? `<span class="fteye" title="${t('Ausgeblendet durch übergeordneten Ordner')}">🙈</span>` : `<button class="fteye" data-act="fthide" data-p="${esc(n.path)}" title="${t(own ? 'Ordner einblenden' : 'Ordner ausblenden')}">${own ? '🙈' : '👁'}</button>`)
      + `</div>`;
  };
  el.innerHTML = `<div class="fthead"><b>📁 ${t('Ordner')}</b><button class="ib" data-act="ftclose" title="${t('Schließen')}">✕</button></div>
    <p class="muted fthint">${t('Klicke einen Ordner, um nur seine Bilder (mit Unterordnern) zu sehen. Mit 👁 blendest du einen Ordner (z. B. Bildschirmfotos) überall in der App aus – die Dateien bleiben unberührt.')}</p>
    <div class="ftrow${!S.filt.folder ? ' on' : ''}" data-act="ftpick" data-p=""><span class="ftx"></span><span class="ftn">🗂️ ${t('Alle Ordner')}</span><small>${nf(S.index ? S.index.items.length : 0)}</small></div>
    <div class="ftlist">${rows.length ? rows.map(row).join('') : `<p class="muted">${t('Keine Ordner gefunden.')}</p>`}</div>
    ${S.hidden.length ? `<button class="btn ftall" data-act="ftshowall">👁 ${t('Ausgeblendete Ordner wieder einblenden')} (${nf(S.hidden.length)})</button>` : ''}`;
}
// 1.4.1: ganze Tage in der Mehrfachauswahl
function dayIds(day) { return S.list.filter((m) => m.day === day).map((m) => m.id); }
function dayLabel(day) { const ids = dayIds(day); return ids.length && ids.every((id) => S.sel.has(id)) ? t('Tag abwählen') : t('Tag auswählen'); }
function toggleDay(day) {
  const ids = dayIds(day); if (!ids.length) return;
  if (ids.every((id) => S.sel.has(id))) ids.forEach((id) => S.sel.delete(id)); else ids.forEach((id) => S.sel.add(id));
  S.selecting = S.sel.size > 0; S.selList = S.list; S.selAnchor = ids[ids.length - 1]; syncSelUi();
}
function applyFilter() {
  const T = S.filt.types, q = S.filt.q, lang = getLang();
  const uaAlb = S.filt.ualbum ? S.albums.find((a) => a.id === S.filt.ualbum) : null; if (S.filt.ualbum && !uaAlb) S.filt.ualbum = null; const ua = uaAlb ? new Set(uaAlb.items) : null;
  const fo = S.filt.folder; const foHidden = fo && C.isHidden(fo + '/x', S.hidden);
  const base = !S.index ? [] : fo ? S.index._all.filter((m) => C.inFolder(m.rel, fo) && (foHidden || !C.isHidden(m.rel, S.hidden))) : S.index.items;
  S.list = base.filter((m) => {
    if (T.has('p') && m.t !== 'p') return false; if (T.has('v') && m.t !== 'v') return false;
    if (T.has('o') && !m.o) return false; if (T.has('g') && m.lat == null) return false; if (T.has('f') && !m.fav) return false;
    if (S.filt.album && m.album !== S.filt.album) return false;
    if (S.filt.orient) { const r = arOf(m); if (S.filt.orient === 'q' ? r <= 1.02 : r >= 0.98) return false; } // 1.4.6: Hoch/Quer
    if (ua && !ua.has(m.id)) return false; if (S.filt.src && m.src !== S.filt.src) return false;
    return C.matchQuery(m, q, lang);
  });
  S.days = C.sortAndGroup(S.list, S.sort); S.list = S.days.flatMap(([, ms]) => ms);
  if (S.settings.timeline === false && S.list.length) S.days = [['*', S.list]]; // 1.4.6: Zeitleiste aus
  renderFeed(); buildScrub(); updStats();
}
const io = new IntersectionObserver((es) => es.forEach((e) => (e.isIntersecting ? loadTile(e.target) : unloadTile(e.target))), { rootMargin: '700px 0px' });
let feedDone = 0;
function tileEl(m, list) {
  const tl = document.createElement('div'); tl.className = 'tile'; tl.dataset.i = m.id; tl.style.setProperty('--ar', arOf(m));
  tl.innerHTML = `${m.fav ? '<span class="fav">♥</span>' : ''}<div class="ic">${m.o ? '<span title="Sticker">✎</span>' : ''}${m.lat != null ? '<span title="Ort">⌖</span>' : ''}</div>${m.t === 'v' ? '<span class="vid">▶</span>' : ''}${S.fresh.has(m.id) ? `<span class="newb">${t('NEU')}</span>` : ''}<span class="selc"></span>`;
  if (S.sel.has(m.id)) tl.classList.add('sel');
  tl._list = list; return tl;
}
// 1.2.1: Ganze Bilder – jede Kachel hat das Seitenverhältnis ihres Fotos (bekannt aus den Vorschaubildern, sonst geschätzt)
function arOf(m) { const r = S.ratio && S.ratio[m.id]; return r > 0 ? r : m.t === 'v' ? 0.5625 : 0.75; }
function learnAr(tl, m, im) {
  if (!im.naturalWidth || !im.naturalHeight) return; const r = Math.round((im.naturalWidth / im.naturalHeight) * 1000) / 1000;
  if (!S.ratio) S.ratio = {}; if (Math.abs((S.ratio[m.id] || 0) - r) < 0.01) return; S.ratio[m.id] = r; tl.style.setProperty('--ar', r);
}
// Vorschaubilder: aus dem Cache, sonst aus dem Original erzeugen (max. 4 gleichzeitig) und speichern
const genQ = []; let genRun = 0;
function loadTile(tl) {
  if (tl._l) return; tl._l = 1; const m = byId.get(tl.dataset.i); if (!m) return;
  const im = new Image(); im.className = 'th'; im.decoding = 'async'; im.draggable = false;
  im.onload = () => { im.classList.add('in'); learnAr(tl, m, im); };
  im.onerror = () => {
    im.onerror = null;
    // 1.4.1: Sofort-Vorschau aus der Datei zeigen, bis das scharfe Vorschaubild fertig ist
    const q = A.quick && A.quick(S.lib, m);
    if (q && tl._l) { const lq = new Image(); lq.className = 'th lq'; lq.decoding = 'async'; lq.draggable = false; lq.onload = () => { lq.classList.add('in'); learnAr(tl, m, lq); }; lq.onerror = () => lq.remove(); lq.src = q; tl.insertBefore(lq, im); }
    genQ.unshift([tl, im, m]); pumpGen();
  };
  im.src = A.thumb(S.lib, m); tl.prepend(im);
  if (m.o && S.settings.overlays !== false) { const o = new Image(); o.className = 'ov'; o.src = A.overlay(S.lib, m); tl.insertBefore(o, tl.querySelector('.ic')); }
}
function unloadTile(tl) { if (!tl._l) return; tl._l = 0; tl.querySelectorAll('img').forEach((e) => e.remove()); }
function pumpGen() {
  while (genRun < 6 && genQ.length) {
    const [tl, im, m] = genQ.shift(); if (!tl._l || !tl.isConnected) continue; genRun++;
    makeThumb(m).then((url) => { if (url) { im.onload = () => { im.classList.add('in'); learnAr(tl, m, im); setTimeout(() => { const lq = tl.querySelector('.lq'); if (lq) lq.remove(); }, 450); }; im.src = url; A.saveThumb(S.lib, m.id, url); } else im.remove(); }).finally(() => { genRun--; pumpGen(); });
  }
}
function drawThumb(el, w, h) { const c = document.createElement('canvas'); const s = Math.min(1, 360 / Math.max(w, h)); c.width = Math.max(1, Math.round(w * s)); c.height = Math.max(1, Math.round(h * s)); c.getContext('2d').drawImage(el, 0, 0, c.width, c.height); return c.toDataURL('image/jpeg', 0.8); }
function makeThumb(m) {
  return new Promise((res) => {
    const src = A.media(S.lib, m);
    if (m.t === 'p') { const im = new Image(); im.onload = () => { try { res(drawThumb(im, im.naturalWidth, im.naturalHeight)); } catch { res(null); } }; im.onerror = () => res(null); im.src = src; return; }
    const v = document.createElement('video'); v.muted = true; v.preload = 'metadata'; v.playsInline = true; let done = false;
    const fin = (ok) => { if (done) return; done = true; let u = null; try { if (ok && v.videoWidth) u = drawThumb(v, v.videoWidth, v.videoHeight); } catch { /* */ } v.removeAttribute('src'); v.load(); res(u); };
    v.onloadeddata = () => { v.currentTime = Math.min(0.4, (v.duration || 1) / 3); }; v.onseeked = () => fin(true); v.onerror = () => fin(false); setTimeout(() => fin(v.readyState >= 2), 9000); v.src = src;
  });
}
let byId = new Map();
function renderFeed() {
  byId = new Map((S.index ? S.index._all || S.index.items : []).map((m) => [m.id, m]));
  const f = $('#feed'); f.innerHTML = ''; io.disconnect(); feedDone = 0;
  if (window.SCGuideUI && S.view === 'feed' && S.days.length) SCGuideUI.feedCard(f);
  const ua = S.filt.ualbum && S.albums.find((a) => a.id === S.filt.ualbum);
  if (S.filt.album || ua || S.filt.folder) f.innerHTML = `<div class="row" style="margin:14px 0 0">${S.filt.folder ? `<span class="chip on" data-act="clearfolder" title="${esc(S.filt.folder)}">✕ 📁 ${esc(S.filt.folder)}</span>` : ''}${S.filt.album ? `<span class="chip on" data-act="clearalbum">✕ ${esc(S.filt.album)}</span>` : ''}${ua ? `<span class="chip on" data-act="clearalbum">✕ ★ ${esc(ua.name)}</span>` : ''}</div>`;
  if (!S.days.length) { f.insertAdjacentHTML('beforeend', `<div class="empty">${ua && !ua.items.length ? t('Dieses Album ist noch leer. Halte im Feed ein Bild gedrückt (oder Rechtsklick), wähle Bilder aus und tippe auf „Zum Album“.') : S.index && S.index.items.length ? t('Nichts gefunden.') : ''}</div>`); return; }
  moreDays(30);
}
function moreDays(n) {
  const f = $('#feed'); const frag = document.createDocumentFragment();
  for (let k = 0; k < n && feedDone < S.days.length; k++, feedDone++) {
    const [d, ms] = S.days[feedDone]; const sec = document.createElement('section'); sec.className = 'day'; sec.dataset.day = d;
    sec.innerHTML = `<h3>${d === '*' ? (S.settings.timeline === false ? t('Alle ohne Zeitleiste') + ' · ' : '') + sortLabel(S.sort) : fmtDay(d)} <small>${ms.length === 1 ? t('{0} Element', 1) : t('{0} Elemente', nf(ms.length))}</small>${d !== '*' ? `<button class="daysel" data-act="daysel" data-day="${d}">${dayLabel(d)}</button>` : ''}</h3>`;
    const g = document.createElement('div'); g.className = 'grid just'; for (const m of ms) { const tl = tileEl(m, S.list); g.appendChild(tl); io.observe(tl); } sec.appendChild(g); frag.appendChild(sec);
  }
  f.appendChild(frag);
  if (feedDone < S.days.length) { const s = document.createElement('div'); s.style.height = '40px'; s.className = 'more'; f.appendChild(s); new IntersectionObserver((es, o) => { if (es[0].isIntersecting) { o.disconnect(); s.remove(); moreDays(30); } }, { root: $('#v-feed'), rootMargin: '1400px' }).observe(s); }
}
function jumpTo(prefix) {
  if (S.days[0] && S.days[0][0] === '*') { S.sort = 'new'; setSetting({ sort: 'new' }); buildChrome(); applyFilter(); }
  const idx = S.days.findIndex(([d]) => d.startsWith(prefix) || (S.sort === 'old' ? d > prefix : d < prefix)); if (idx < 0) return;
  showView('feed'); while (feedDone <= idx && feedDone < S.days.length) { const s = $('#feed .more'); if (s) s.remove(); moreDays(40); }
  const el = $(`#feed .day[data-day="${S.days[idx][0]}"]`); if (el) el.scrollIntoView({ block: 'start' });
}
function buildScrub() {
  const s = $('#scrub'); $$('.yr,.mo', s).forEach((e) => e.remove()); const flat = S.days.length && S.days[0][0] === '*'; s.style.display = flat ? 'none' : ''; if (!S.days.length || flat) return;
  const marks = C.monthMarks(S.days.map(([d]) => d)); S._marks = marks;
  const years = [...new Set(marks.map((m) => m.ym.slice(0, 4)))]; const H = (s.clientHeight || 600) - 60; let last = -99;
  const cur = S._scrubYear || years[0];
  for (const y of years) {
    const pos = marks.find((m) => m.ym.startsWith(y)).i / S.days.length; let top = 20 + pos * H; if (top - last < 18) top = last + 18; last = top;
    const e = document.createElement('div'); e.className = 'yr' + (y === cur ? ' cur' : ''); e.textContent = y; e.style.top = top + 'px'; e.dataset.act = 'jump'; e.dataset.p = y; s.appendChild(e);
    if (y === cur) { // Monate des aktuellen Jahres direkt darunter, anklickbar
      for (const m of marks.filter((x) => x.ym.startsWith(y))) { last += 15; const mo = document.createElement('div'); mo.className = 'mo'; mo.textContent = C.MON_SHORT[+m.ym.slice(5) - 1].slice(0, 3); mo.style.top = last + 'px'; mo.dataset.act = 'jump'; mo.dataset.p = m.ym; s.appendChild(mo); }
      last += 6;
    }
  }
}
// Ziehen an der Leiste: springt monatsgenau, die Blase zeigt Monat und Jahr
(() => {
  const s = $('#scrub'); let drag = false;
  const at = (ev) => { const r = s.getBoundingClientRect(); const f = Math.min(1, Math.max(0, (ev.clientY - r.top - 20) / (r.height - 60))); const marks = S._marks || []; if (!marks.length) return; let k = 0; const target = f * S.days.length; for (let i = 0; i < marks.length; i++) if (marks[i].i <= target) k = i; const m = marks[k]; const l = $('#scrub .lbl'); l.textContent = `${MON()[+m.ym.slice(5) - 1]} ${m.ym.slice(0, 4)}`; l.style.top = (ev.clientY - r.top - 14) + 'px'; l.classList.add('show'); if (m.ym !== s._last) { s._last = m.ym; jumpTo(m.ym); } };
  s.addEventListener('pointerdown', (ev) => { if (ev.target.dataset.act) return; drag = true; s.setPointerCapture(ev.pointerId); s.classList.add('drag'); at(ev); });
  s.addEventListener('pointermove', (ev) => { if (drag) at(ev); });
  const end = () => { drag = false; s.classList.remove('drag'); const l = $('#scrub .lbl'); clearTimeout(l._t); l._t = setTimeout(() => { l.classList.remove('show'); l.style.top = ''; }, 900); };
  s.addEventListener('pointerup', end); s.addEventListener('pointercancel', end);
})();
$('#v-feed').addEventListener('scroll', () => {
  const sec = document.elementFromPoint(innerWidth > 820 ? innerWidth / 2 + 100 : innerWidth / 2, 140); const d = sec && sec.closest('.day'); const l = $('#scrub .lbl');
  if (d) { const [y, m] = d.dataset.day.split('-'); if (S._scrubYear !== y) { S._scrubYear = y; buildScrub(); } l.textContent = `${MON()[+m - 1]} ${y}`; l.classList.add('show'); clearTimeout(l._t); l._t = setTimeout(() => l.classList.remove('show'), 1100); }
}, { passive: true });

// ---------------- Großansicht ----------------
const lb = { list: [], i: 0, play: null, dur: 5000 };
function openLb(list, m, autoplay) { lb.list = list; lb.i = Math.max(0, list.indexOf(m)); $('#lb').classList.add('on'); showLb(); if (autoplay) togglePlay(true); }
function showLb() {
  const m = lb.list[lb.i]; if (!m) return; const box = $('#lbmedia'); box.innerHTML = ''; box.classList.remove('vp', 'vpshow', 'vppaused');
  // 1.4.3: private Einträge: kein Favorit, dafür „Zurück auf den PC“ und „Endgültig löschen“; sonst Schloss zum Verschieben
  const priv = isPrivItem(m); const canPriv = !priv && A.mode === 'native' && S.lib !== A.DEMO_ID && window.SCPrivate;
  $('#lbtop').innerHTML = `<button class="ib" data-act="lbclose" title="Esc">${svg('close')}</button><div class="d">${fmtDay(m.day)} <small>${fmtTime(m)} · ${lb.i + 1} / ${nf(lb.list.length)}</small></div><div class="sp"></div>
    ${window.SCTrash && !m.vault ? (SCTrash.isTrash(m) ? `<button class="ib" data-act="lbuntrash" title="${t('Wiederherstellen')}">↩</button>` : `<button class="ib" data-act="lbtrash" title="${t('Löschen')} (Entf)">🗑</button>`) : ''}
    ${priv ? `<button class="ib" data-act="lbrestore" title="${t('Wieder in Fotos zeigen')}">🔓</button>`
      : `<button class="ib ${m.fav ? 'on' : ''}" data-act="fav" title="F">${svg('heart')}</button>${canPriv ? `<button class="ib" data-act="lbprivate" title="${t('In den privaten Bereich')}">🔒</button>` : ''}`}${m.o ? `<button class="ib ${S.settings.overlays !== false ? 'on' : ''}" data-act="ovtoggle" title="S">${svg('sticker')}</button>` : ''}
    ${m.t === 'v' && S.lib !== A.DEMO_ID ? `<button class="ib ${S.settings.muted ? 'on' : ''}" data-act="mute" title="M – ${t('Ton an/aus')}">${svg(S.settings.muted ? 'mute' : 'vol')}</button><input class="vol" id="lbvol" type="range" min="0" max="100" value="${Math.round((S.settings.volume ?? 1) * 100)}" title="${t('Lautstärke')}">` : ''}
    <button class="ib ${lb.play ? 'on' : ''}" data-act="play" title="Leertaste">${svg('play')}</button><button class="ib" data-act="lbinfo" title="i">${svg('info')}</button>`;
  let el;
  lb.vc = null;
  if (m.t === 'v' && (S.lib !== A.DEMO_ID || m.vault)) { el = document.createElement('video'); el.src = A.media(S.lib, m); el.controls = false; el.autoplay = true; el.loop = !lb.play; el.playsInline = true; el.muted = !!S.settings.muted; el.volume = Math.min(1, Math.max(0, S.settings.volume ?? 1)); el.onended = () => { if (lb.play) nextLb(1); }; }
  else { el = new Image(); el.src = A.media(S.lib, m); }
  box.appendChild(el);
  // 1.3.0: Video-Bedienung wie Cine Wave (Gesten, Tasten, Rechtsklick-Menü, Tempo, Bildformat, Screenshot)
  // 1.4.3: Touch Menü (10 s zurück, Play, 10 s vor) und Wischen spult; Voriges/Nächstes über die Pfeile
  if (el.tagName === 'VIDEO' && !lb.play) lb.vc = SCVideo.attach(el, videoOpts(box, m, { touchMenu: true, seekSwipe: true }));
  if (m.o && S.settings.overlays !== false) { const o = new Image(); o.className = 'ov'; o.src = A.overlay(S.lib, m); box.appendChild(o); }
  $('#lb').classList.toggle('kb', !!lb.play && (m.t === 'p' || S.lib === A.DEMO_ID));
  $('#lb').classList.toggle('play', !!lb.play);
  // Diashow-Übergang (Premium): Schieben, Überblenden, Zoom
  box.classList.remove('tr-slide', 'tr-fade', 'tr-zoom'); void box.offsetWidth;
  if (lb.play) box.classList.add('tr-' + (premium() ? S.settings.transition || 'slide' : 'slide'));
  renderAside(m);
  clearTimeout(lb.play && lb.timer);
  if (lb.play && (m.t === 'p' || S.lib === A.DEMO_ID)) { lb.timer = setTimeout(() => nextLb(1), lb.dur); runProg(lb.dur); } else runProg(0);
  const n = lb.list[lb.i + 1]; if (n && n.t === 'p') new Image().src = A.media(S.lib, n);
}
function applyVolume() { const v = $('#lbmedia video'); if (v) { v.muted = !!S.settings.muted; v.volume = Math.min(1, Math.max(0, S.settings.volume ?? 1)); } }
document.addEventListener('input', (e) => { if (e.target.id === 'lbvol') { S.settings.volume = e.target.value / 100; if (S.settings.muted && e.target.value > 0) S.settings.muted = false; applyVolume(); clearTimeout(applyVolume._t); applyVolume._t = setTimeout(() => setSetting({ volume: S.settings.volume, muted: S.settings.muted }), 400); } });
function runProg(ms) { const p = $('#lb .prog'); p.style.transition = 'none'; p.style.width = '0'; if (!ms) return; requestAnimationFrame(() => requestAnimationFrame(() => { p.style.transition = `width ${ms}ms linear`; p.style.width = '100%'; })); }
function videoOpts(host, m, extra) {
  return Object.assign({ host, vertical: true,
    setVolume: (v) => { S.settings.volume = v; S.settings.muted = v === 0; const r = $('#lbvol'); if (r) r.value = Math.round(v * 100); clearTimeout(S._vt); S._vt = setTimeout(() => setSetting({ volume: v, muted: v === 0 }), 400); },
    onScreenshot: (video) => videoShot(video, m) }, extra || {});
}
async function videoShot(video, m) {
  try {
    const c = document.createElement('canvas'); c.width = video.videoWidth; c.height = video.videoHeight; c.getContext('2d').drawImage(video, 0, 0);
    const url = c.toDataURL('image/png'); const name = 'SnapChronik_' + (m ? m.d.replace(/[-: ]/g, '').slice(0, 14) : 'video') + '_' + Math.round(video.currentTime * 1000) + '.png';
    if (A.saveShot) { const r = await A.saveShot(name, url); if (r && r.path) { toast('📸 ' + t('Screenshot gespeichert: {0}', r.path)); return; } }
    const a = document.createElement('a'); a.href = url; a.download = name; a.click(); toast('📸 ' + t('Screenshot gespeichert'));
  } catch { toast(t('Screenshot nicht möglich')); }
}
function showLbTopOnly() { const b = $('#lbtop [data-act=mute]'); if (b) { b.classList.toggle('on', !!S.settings.muted); b.innerHTML = svg(S.settings.muted ? 'mute' : 'vol'); } }
function nextLb(d) { lb.i = (lb.i + d + lb.list.length) % lb.list.length; showLb(); }
function closeLb() { $('#lb').classList.remove('on'); $('#lbmedia').innerHTML = ''; lb.play = null; clearTimeout(lb.timer); if (S.view === 'favs') renderFavs(); }
function togglePlay(on) { lb.play = on === undefined ? !lb.play : on; lb.dur = premium() && S.settings.slideMs ? S.settings.slideMs : 5000; showLb(); }
function renderAside(m) {
  const ll = m.lat != null ? `${m.lat}, ${m.lon}` : null; const native = A.mode === 'native' && S.lib !== A.DEMO_ID;
  const srcTxt = { snap: 'Snapchat-Export', insta: 'Instagram-Export', fb: 'Facebook-Export', exif: 'EXIF', video: 'Video-Metadaten', name: L(`Dateiname`, `File name`), mtime: L(`Dateidatum (unsicher)`, `File date (uncertain)`), folder: L(`Ordnername (geschätzt)`, `Folder name (estimated)`) }[m.src] || m.src;
  $('#lbaside').innerHTML = `<h3 style="margin:0 0 14px">${t('Info')}</h3>
  <div class="r">${svg('chron')}<div>${fmtDay(m.day)}<small>${fmtTime(m)} · ${esc(srcTxt)}</small></div></div>
  <div class="r">${svg('albums')}<div>${m.t === 'v' ? 'Video' : t('Fotos').replace(/s$/, '')}${m.o ? ' · Sticker' : ''}<small>${esc(m.rel)}</small>${m.album ? `<small>${esc(m.album)}</small>` : ''}</div></div>
  ${m.c ? `<div class="r">${svg('check')}<div style="color:var(--acc)">${m.c === 'none' ? t('Kein Datum') : m.c === 'folder' ? t('Passt nicht zum Ordner') + (m.cr ? ` (${C.fmtRange(m.cr[0], m.cr[1])})` : '') : t('Ordner „Datum passt nicht“')}</div></div>` : ''}
  ${ll ? `<div class="r">${svg('map')}<div>${t('Aufnahmeort')}<small>${ll} · ${nearestCity(m.lat, m.lon)}</small></div></div><canvas id="mini"></canvas>` : `<div class="r">${svg('map')}<div class="muted">${t('Kein Ort gespeichert')}</div></div>`}
  ${isPrivItem(m) ? `<div class="r"><span>🔒</span><div>${t('Privater Bereich')}</div></div>` : ''}
  ${!isPrivItem(m) && C.dirOf(m.rel) ? `<div class="row" style="margin-top:12px"><button class="btn" data-act="hidefolder" data-p="${esc(C.dirOf(m.rel))}" title="${esc(C.dirOf(m.rel))}">🙈 ${t('Diesen Ordner in Fotos ausblenden')}</button></div>` : ''}
  ${native && !m.vault ? `<div class="row" style="margin-top:16px"><button class="btn" data-act="showfile">${svg('folder')} ${t('Im Ordner zeigen')}</button><button class="btn" data-act="openfile">${svg('open')} ${t('Öffnen')}</button></div>` : ''}
  ${isPrivItem(m) ? '' : `<div class="row" style="margin-top:10px"><button class="btn" data-act="lbcal" data-d="${m.day}">${svg('cal')} ${t('Kalender')}</button></div>`}
  <p class="muted" style="font-size:12px;margin-top:20px">← → · ${L(`Leertaste Diashow`, `Space slideshow`)} · i Info · F ${t('Favoriten')} · Esc</p>${m.t === 'v' ? `<p class="muted" style="font-size:12px">${L(`Video: Leertaste/K Play · J/L ±10 s · Umschalt+←/→ ±5 s · ↑↓ Lautstärke · < > Tempo · A Bildformat · P Screenshot · Doppelklick Vollbild · Rechtsklick Menü`, `Video: Space/K play · J/L ±10 s · Shift+←/→ ±5 s · ↑↓ volume · < > speed · A aspect · P screenshot · double-click fullscreen · right-click menu`)}</p>` : ''}`;
  if (m.lat != null && $('#lb').classList.contains('info')) setTimeout(() => drawMini($('#mini'), m), 280);
}
(function swipe() {
  let x0 = null, y0 = 0, onVid = false; const st = $('#lb .stage');
  st.addEventListener('touchstart', (e) => { x0 = e.touches[0].clientX; y0 = e.touches[0].clientY; onVid = !!e.target.closest('video,.vpbar,.vpcenter'); }, { passive: true });
  st.addEventListener('touchend', (e) => { if (x0 === null) return; const dx = e.changedTouches[0].clientX - x0, dy = e.changedTouches[0].clientY - y0; x0 = null; if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy)) { if (!onVid || lb.play) nextLb(dx < 0 ? 1 : -1); } else if (dy > 90 && !onVid) closeLb(); }, { passive: true });
  // 1.2.2: auch mit der Maus ziehen und mit zwei Fingern auf dem Touchpad wischen
  let mx = null, my = 0;
  st.addEventListener('mousedown', (e) => { if (e.button !== 0 || e.target.closest('video,button,[data-act],input')) return; e.preventDefault(); mx = e.clientX; my = e.clientY; });
  window.addEventListener('mouseup', (e) => { if (mx === null) return; const dx = e.clientX - mx, dy = e.clientY - my; mx = null; if ($('#lb').classList.contains('on') && Math.abs(dx) > 60 && Math.abs(dx) > Math.abs(dy)) nextLb(dx < 0 ? 1 : -1); });
  let acc = 0, lock = 0;
  st.addEventListener('wheel', (e) => {
    if (Math.abs(e.deltaX) <= Math.abs(e.deltaY)) return; e.preventDefault();
    if (Date.now() < lock) return; acc += e.deltaX;
    if (Math.abs(acc) > 80) { nextLb(acc > 0 ? 1 : -1); acc = 0; lock = Date.now() + 450; }
  }, { passive: false });
})();
function isPrivItem(m) { return !!(m && (m.vault || (S.priv && S.priv.has(m.id)))); }
async function toggleFav(m) { if (!m || isPrivItem(m)) return;
  m.fav = !m.fav; if (m.fav) S.favs.add(m.id); else S.favs.delete(m.id);
  await A.setFavs(S.lib, [...S.favs]); showLb();
  const tl = $(`#feed .tile[data-i="${m.id}"]`); if (tl) { const f = $('.fav', tl); if (m.fav && !f) tl.insertAdjacentHTML('afterbegin', '<span class="fav">♥</span>'); else if (!m.fav && f) f.remove(); }
}

// ---------------- Favoriten (1.2.1) ----------------
function renderFavs() {
  const el = $('#favs'); const en = getLang() === 'en';
  const list = (S.index ? S.index.items : []).filter((m) => m.fav);
  const ph = list.filter((m) => m.t === 'p').length;
  el.innerHTML = `<div class="favhead"><div><h1 class="v">♥ ${t('Favoriten')}</h1><p class="sub">${list.length ? `${t('{0} Elemente', nf(list.length))} · ${vids(list.length - ph)} · ${nf(ph)} ${t('Fotos')}` : ''}</p></div>
    ${list.length ? `<div class="row"><button class="btn" data-act="favreels">▶ <span>${t('Snap-Feed')}</span></button><button class="btn pri" data-act="favshow">${svg('play')}<span>${t('Diashow starten')}</span></button><button class="btn" data-act="favframe">${svg('frame')}<span>${t('Bilderrahmen')}</span>${premium() ? '' : ' <i class="pro">PRO</i>'}</button></div>` : ''}</div>
    ${list.length ? '' : `<div class="empty favempty"><div class="big">♡</div><b>${L(`Noch keine Favoriten`, `No favorites yet`)}</b><p class="muted">${L(`Öffne ein Foto und tippe auf das Herz (oder drücke F). Hier sammeln sich deine Lieblingsbilder.`, `Open a photo and tap the heart (or press F). Your favorites are collected here.`)}</p></div>`}<div id="favlist"></div>`;
  const host = $('#favlist', el); const by = new Map();
  for (const m of list) { const k = m.day.slice(0, 7); (by.get(k) || by.set(k, []).get(k)).push(m); }
  for (const [ym, ms] of by) {
    const sec = document.createElement('section'); sec.className = 'day';
    sec.innerHTML = `<h3>${MON()[+ym.slice(5) - 1]} ${ym.slice(0, 4)} <small>${ms.length === 1 ? t('{0} Element', 1) : t('{0} Elemente', nf(ms.length))}</small></h3>`;
    const g = document.createElement('div'); g.className = 'grid just'; for (const m of ms) { const tl = tileEl(m, list); g.appendChild(tl); io.observe(tl); } sec.appendChild(g); host.appendChild(sec);
  }
}

// ---------------- Rückblick ----------------
function renderBack() {
  const b = $('#back'); const items = S.index ? S.index.items : []; if (!items.length) { b.innerHTML = `<div class="empty">${t('Nichts gefunden.')}</div>`; return; }
  const now = new Date(); const md = `-${C.pad(now.getMonth() + 1)}-${C.pad(now.getDate())}`;
  const today = new Map(); for (const m of items) if (m.day.endsWith(md) && !m.day.startsWith(String(now.getFullYear()))) (today.get(m.day) || today.set(m.day, []).get(m.day)).push(m);
  const years = [...new Set(items.map((m) => m.day.slice(0, 4)))].sort().reverse();
  b.innerHTML = `<h1 class="v">${t('Rückblick')}</h1><p class="sub">${t('{0} Erinnerungen', nf(items.length))}</p>
    <h3 class="s">${t('Jahresrückblick')} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}</h3><div class="stories" id="s0"></div>
    <h3 class="s">${t('An diesem Tag')} – ${now.toLocaleDateString(getLocale(), { day: 'numeric', month: 'long' })}</h3><div class="stories" id="s1"></div>
    <h3 class="s">${t('Deine aktivsten Tage')}</h3><div class="stories" id="s2"></div><h3 class="s">${t('Zufällige Monate')}</h3><div class="stories" id="s3"></div>`;
  for (const y of years.slice(0, 8)) { const e = document.createElement('div'); e.className = 'story wrap'; e.innerHTML = `<div>${y}<small>Wrapped</small></div>${premium() ? '' : '<span class="lock">PRO</span>'}`; e.dataset.act = 'wrapped'; e.dataset.y = y; $('#s0').appendChild(e); }
  const story = (title, sub, ms, host) => { const e = document.createElement('div'); e.className = 'story'; const m = ms[Math.floor(ms.length / 2)]; const im = new Image(); im.src = A.thumb(S.lib, m); im.onerror = () => { im.onerror = null; makeThumb(m).then((u) => u && (im.src = u)); }; e.appendChild(im); e.insertAdjacentHTML('beforeend', `<div class="t">${esc(title)}<small>${esc(sub)}</small></div>`); e.onclick = () => openLb(ms, ms[0], true); host.appendChild(e); };
  if (!today.size) $('#s1').innerHTML = `<p class="muted">${t('Heute gibt es keine Erinnerungen aus früheren Jahren.')}</p>`;
  [...today.entries()].sort().reverse().forEach(([d, ms]) => { const n = now.getFullYear() - +d.slice(0, 4); story(t(n === 1 ? 'Vor {0} Jahr' : 'Vor {0} Jahren', n), `${d.slice(0, 4)} · ${ms.length}`, ms, $('#s1')); });
  const byD = new Map(); for (const m of items) (byD.get(m.day) || byD.set(m.day, []).get(m.day)).push(m);
  [...byD.entries()].sort((a, c) => c[1].length - a[1].length).slice(0, 8).forEach(([d, ms]) => story(fmtDay(d).split(', ')[1], `${ms.length} ${t('Erinnerungen')}`, ms, $('#s2')));
  const byM = new Map(); for (const m of items) { const k = m.day.slice(0, 7); (byM.get(k) || byM.set(k, []).get(k)).push(m); }
  const keys = [...byM.keys()]; for (let i = 0; i < 8 && keys.length; i++) { const k = keys.splice(Math.floor(Math.random() * keys.length), 1)[0]; const ms = byM.get(k); story(`${MON()[+k.slice(5) - 1]} ${k.slice(0, 4)}`, `${ms.length} ${t('Erinnerungen')}`, ms.filter((_, j) => j % Math.max(1, Math.floor(ms.length / 40)) === 0), $('#s3')); }
}
// Wrapped: animierte Jahres-Story
function wrapped(y) {
  if (!premium()) return premiumNeeded('wrapped');
  const items = S.index.items.filter((m) => m.day.startsWith(y)); if (!items.length) return;
  const byM = new Array(12).fill(0); const byD = new Map(); for (const m of items) { byM[+m.day.slice(5, 7) - 1]++; byD.set(m.day, (byD.get(m.day) || 0) + 1); }
  const topM = byM.indexOf(Math.max(...byM)); const topD = [...byD.entries()].sort((a, b) => b[1] - a[1])[0];
  const nVid = items.filter((m) => m.t === 'v').length; const places = new Set(items.filter((m) => m.lat != null).map((m) => nearestCity(m.lat, m.lon))); places.delete('');
  const pick = (arr, n) => { const out = []; const step = Math.max(1, Math.floor(arr.length / n)); for (let i = 0; i < arr.length && out.length < n; i += step) out.push(arr[i]); return out; };
  const en = getLang() === 'en';
  const slides = [
    { bg: pick(items, 1)[0], html: `<div><div style="font-size:18px;opacity:.8">${L(`Dein`, `Your`)}</div><div class="big">${y}</div><h2>${L(`in Snap Chronik`, `in Snap Chronik`)}</h2></div>` },
    { bg: pick(items, 3)[1], html: `<div><div class="big" data-count="${items.length}">0</div><h2>${L(`Erinnerungen gespeichert`, `memories saved`)}</h2><p>${nf(items.length - nVid)} ${t('Fotos')} · ${vids(nVid)}</p></div>` },
    { bg: byD.size && items.find((m) => m.day === topD[0]), html: `<div><div style="opacity:.8">${L(`Dein aktivster Tag`, `Your busiest day`)}</div><h2 style="font-size:38px">${fmtDay(topD[0])}</h2><div class="big" data-count="${topD[1]}">0</div><p>${L(`Snaps an einem Tag`, `snaps on one day`)}</p><div class="collage">${pick(items.filter((m) => m.day === topD[0]), 6).map((m, i) => `<img data-id="${m.id}" src="${A.thumb(S.lib, m)}" style="animation-delay:${i * 0.12}s">`).join('')}</div></div>` },
    { bg: items.find((m) => +m.day.slice(5, 7) - 1 === topM), html: `<div><div style="opacity:.8">${L(`Top-Monat`, `Top month`)}</div><div class="big">${MON()[topM]}</div><p>${nf(byM[topM])} ${t('Erinnerungen')}</p><div class="mbars" style="height:120px;width:min(420px,80vw);margin:20px auto 0">${byM.map((v) => `<i style="height:${Math.max(3, (v / Math.max(...byM)) * 100)}%"></i>`).join('')}</div></div>` },
    places.size ? { bg: items.find((m) => m.lat != null), html: `<div><div class="big" data-count="${places.size}">0</div><h2>${L(`Orte`, `places`)}</h2><p>${[...places].slice(0, 6).map(esc).join(' · ')}</p></div>` } : null,
    { bg: pick(items, 9)[4], html: `<div><h2>${L(`Was für ein Jahr!`, `What a year!`)}</h2><div class="collage">${pick(items, 9).map((m, i) => `<img data-id="${m.id}" src="${A.thumb(S.lib, m)}" style="animation-delay:${i * 0.08}s">`).join('')}</div></div>` },
  ].filter(Boolean);
  const w = $('#wrapped'); let k = 0, tmr;
  w.innerHTML = `<div class="bars">${slides.map(() => '<i><b></b></i>').join('')}</div><button class="ib x" id="wx">${svg('close')}</button><div id="wslide"></div>`; w.classList.add('on');
  const show = () => {
    clearTimeout(tmr); const s = slides[k];
    $('#wslide').innerHTML = `<div class="bgimg" style="background-image:url('${s.bg ? A.thumb(S.lib, s.bg) : ''}'),url('${s.bg && s.bg.t === 'p' ? A.media(S.lib, s.bg) : ''}')"></div><div class="slide">${s.html}</div>`;
    $$('#wslide img').forEach((im) => { im.onerror = () => { im.onerror = null; const m = byId.get(im.dataset.id); if (m) makeThumb(m).then((u) => { if (u) im.src = u; }); }; });
    $$('#wrapped .bars b').forEach((b, i) => { b.style.transition = 'none'; b.style.width = i < k ? '100%' : '0'; });
    const cur = $$('#wrapped .bars b')[k]; requestAnimationFrame(() => requestAnimationFrame(() => { cur.style.transition = 'width 5s linear'; cur.style.width = '100%'; }));
    $$('#wslide [data-count]').forEach((el) => countUp(el, +el.dataset.count));
    w._tmr = tmr = setTimeout(() => { if (k < slides.length - 1 && w.classList.contains('on')) { k++; show(); } }, 5000);
  };
  w.onclick = (e) => { if (e.target.closest('#wx')) { clearTimeout(tmr); clearTimeout(w._tmr); w.classList.remove('on'); w.innerHTML = ''; if (window.SCQuestUI) setTimeout(() => SCQuestUI.successMoment(), 600); return; } k = e.clientX < innerWidth / 3 ? Math.max(0, k - 1) : Math.min(slides.length - 1, k + 1); show(); };
  show();
}
function countUp(el, to) { const t0 = performance.now(); const d = 1200; const step = (now) => { const p = Math.min(1, (now - t0) / d); el.textContent = nf(Math.round(to * (1 - Math.pow(1 - p, 3)))); if (p < 1) requestAnimationFrame(step); }; requestAnimationFrame(step); }

// ---------------- Chronik ----------------
function renderChron() {
  const c = $('#chron'); const items = S.index ? S.index.items : []; if (!items.length) { c.innerHTML = ''; return; }
  const byY = new Map();
  for (const m of items) { const y = +m.day.slice(0, 4); const o = byY.get(y) || byY.set(y, { n: 0, v: 0, mo: Array(12).fill(0), items: [] }).get(y); o.n++; if (m.t === 'v') o.v++; o.mo[+m.day.slice(5, 7) - 1]++; o.items.push(m); }
  const ys = [...byY.keys()].sort((a, b) => b - a);
  c.innerHTML = `<h1 class="v">${t('Chronik')}</h1><p class="sub">${t('{0} Erinnerungen', nf(items.length))} · ${ys[ys.length - 1]} – ${ys[0]}</p><div class="years"></div>`;
  ys.forEach((y, yi) => {
    const o = byY.get(y); const max = Math.max(1, ...o.mo); const card = document.createElement('div'); card.className = 'ycard';
    card.innerHTML = `<h2>${y}</h2><div class="n">${t('{0} Erinnerungen', nf(o.n))} · ${vids(o.v)} · ${nf(o.n - o.v)} ${t('Fotos')}</div><div class="mbars">${o.mo.map((v, i) => `<i style="height:${Math.max(2, (v / max) * 100)}%;animation-delay:${yi * 0.05 + i * 0.03}s" data-t="${MON()[i]}: ${nf(v)}" data-m="${y}-${C.pad(i + 1)}"></i>`).join('')}</div><div class="cover4"></div>`;
    const cov = $('.cover4', card); const step = Math.max(1, Math.floor(o.items.length / 4));
    for (let i = 0; i < 4 && i * step < o.items.length; i++) { const tl = tileEl(o.items[i * step], o.items); cov.appendChild(tl); loadTile(tl); }
    card.onclick = (e) => { if (e.target.closest('.tile')) return; const b = e.target.closest('i[data-m]'); jumpTo(b ? b.dataset.m : String(y)); };
    $('.years', c).appendChild(card);
  });
}

// ---------------- Karte ----------------
const map = { z: 11, cx: 0, cy: 0, tiles: new Map(), online: false, drag: null, reset: true, cities: null, citiesLoading: false };
const t2 = (lat, lon, z) => { const n = 2 ** z; return [((lon + 180) / 360) * n, ((1 - Math.log(Math.tan((lat * Math.PI) / 180) + 1 / Math.cos((lat * Math.PI) / 180)) / Math.PI) / 2) * n]; };
const t2inv = (x, y, z) => { const n = 2 ** z; return [(Math.atan(Math.sinh(Math.PI * (1 - (2 * y) / n))) * 180) / Math.PI, (x / n) * 360 - 180]; };
const geo = () => (S.index ? S.index.items.filter((m) => m.lat != null) : []);
async function loadCities() { if (map.cities || map.citiesLoading) return; map.citiesLoading = true; map.cities = (await A.cities()) || []; if (S.view === 'map') drawMap(); }
function nearestCity(lat, lon) { if (!map.cities) { loadCities(); return ''; } let best = '', bd = 1e9; for (const c of map.cities) { const d = (c[1] - lat) ** 2 + ((c[2] - lon) * Math.cos((lat * Math.PI) / 180)) ** 2; if (d < bd) { bd = d; best = c[0]; } } return bd < 0.04 ? best : ''; }
function renderMap() {
  loadCities();
  const G = geo();
  $('#mapbar').innerHTML = `<span id="mapinfo" class="muted"></span><span class="sp"></span><span class="chip ${map.online ? 'on' : ''}" data-act="maponline">${L(`Online-Karte`, `Online map`)}</span><span class="chip" data-act="mapz" data-d="1">＋</span><span class="chip" data-act="mapz" data-d="-1">－</span><span class="chip" data-act="mapreset">${L(`Zurücksetzen`, `Reset`)}</span><span class="chip" data-act="myloc">${svg('loc')} ${t('Mein Standort')}</span>`;
  if (!G.length) { $('#mapinfo').textContent = L(`In dieser Bibliothek gibt es keine Fotos mit Ort.`, `No photos with location in this library.`); }
  if (map.reset) { mapReset(); map.reset = false; } else drawMap();
}
function mapReset() {
  const G = geo(); if (!G.length) { drawMap(); return; }
  // Schwerpunkt der dichtesten Gegend
  const cell = new Map(); for (const m of G) { const k = Math.round(m.lat * 5) + ',' + Math.round(m.lon * 5); cell.set(k, (cell.get(k) || 0) + 1); }
  const [best] = [...cell.entries()].sort((a, b) => b[1] - a[1])[0]; const [la, lo] = best.split(',').map((v) => v / 5);
  map.z = 10; [map.cx, map.cy] = t2(la, lo, map.z); drawMap();
}
function drawMap() {
  const cv = $('#mapc'); const W = cv.clientWidth, H = cv.clientHeight; if (!W) return; const dpr = devicePixelRatio || 1; cv.width = W * dpr; cv.height = H * dpr; const g = cv.getContext('2d'); g.scale(dpr, dpr);
  const css = getComputedStyle(document.documentElement); const bg = css.getPropertyValue('--panel2').trim(), fg = css.getPropertyValue('--fg').trim(), acc = css.getPropertyValue('--acc').trim();
  g.fillStyle = map.online ? '#e9e5dc' : bg; g.fillRect(0, 0, W, H);
  const z = map.z, Sz = 256, ox = W / 2 - map.cx * Sz, oy = H / 2 - map.cy * Sz;
  if (map.online) {
    const x0 = Math.floor(map.cx - W / 2 / Sz), x1 = Math.floor(map.cx + W / 2 / Sz), y0 = Math.floor(map.cy - H / 2 / Sz), y1 = Math.floor(map.cy + H / 2 / Sz);
    for (let x = x0; x <= x1; x++) for (let y = y0; y <= y1; y++) { if (y < 0 || y >= 2 ** z) continue; const xx = ((x % 2 ** z) + 2 ** z) % 2 ** z; const k = `${z}/${xx}/${y}`; let im = map.tiles.get(k); if (!im) { im = new Image(); im.crossOrigin = 'anonymous'; im.onload = () => drawMap(); im.src = `https://tile.openstreetmap.org/${k}.png`; map.tiles.set(k, im); } if (im.complete && im.naturalWidth) g.drawImage(im, ox + x * Sz, oy + y * Sz, Sz, Sz); }
  } else { g.strokeStyle = 'rgba(128,128,128,.12)'; g.lineWidth = 1; for (let i = ((ox % 64) + 64) % 64; i < W; i += 64) { g.beginPath(); g.moveTo(i, 0); g.lineTo(i, H); g.stroke(); } for (let i = ((oy % 64) + 64) % 64; i < H; i += 64) { g.beginPath(); g.moveTo(0, i); g.lineTo(W, i); g.stroke(); } }
  const G = geo();
  // Pins: nahe Fotos zu einem Pin zusammenfassen, mit Anzahl; anklickbar
  const pts = []; G.forEach((m, i) => { const [x, y] = t2(m.lat, m.lon, z); const px = ox + x * Sz, py = oy + y * Sz; if (px > -30 && py > -30 && px < W + 30 && py < H + 50) pts.push({ x: px, y: py, i }); });
  map.pins = C.clusterPins(pts, 58).map((c) => ({ ...c, items: c.idx.map((i) => G[i]) }));
  map.pinsAll = G;
  // Ortsnamen ohne Überlappung (größte Orte zuerst)
  if (map.cities) {
    const minPop = z >= 12 ? 3000 : z >= 10 ? 15000 : z >= 8 ? 60000 : z >= 6 ? 300000 : 1500000; const used = []; g.font = '600 12px system-ui'; g.textAlign = 'center';
    for (const c of map.cities) {
      if (c[3] < minPop) break; const [x, y] = t2(c[1], c[2], z); const px = ox + x * Sz, py = oy + y * Sz; if (px < 0 || px > W || py < 0 || py > H) continue;
      const w = g.measureText(c[0]).width + 8; if (used.some((u) => Math.abs(u[0] - px) < (u[2] + w) / 2 && Math.abs(u[1] - py) < 18)) continue; used.push([px, py, w]); if (used.length > 70) break;
      g.fillStyle = map.online ? '#111' : fg; g.beginPath(); g.arc(px, py, 2.5, 0, 7); g.fill(); g.lineWidth = 3; g.strokeStyle = map.online ? 'rgba(255,255,255,.9)' : bg; g.strokeText(c[0], px, py - 7); g.fillText(c[0], px, py - 7);
    }
  }
  // Pins zeichnen (nach den Ortsnamen, damit sie oben liegen)
  const onAcc = css.getPropertyValue('--onAcc').trim();
  for (const p of map.pins.slice().reverse()) {
    const n = p.items.length, sel = map.sel === p.items[0].id, big = n > 1;
    const h = big ? 34 : 26, w = big ? 26 : 20;
    g.save(); g.translate(p.x, p.y); g.shadowColor = 'rgba(0,0,0,.35)'; g.shadowBlur = 6; g.shadowOffsetY = 2;
    g.fillStyle = sel ? '#ff3b30' : acc; g.beginPath(); g.moveTo(0, 0); g.bezierCurveTo(-w * 0.15, -h * 0.35, -w / 2, -h * 0.5, -w / 2, -h * 0.72); g.arc(0, -h * 0.72, w / 2, Math.PI, 0); g.bezierCurveTo(w / 2, -h * 0.5, w * 0.15, -h * 0.35, 0, 0); g.fill();
    g.shadowColor = 'transparent'; g.fillStyle = sel ? '#fff' : onAcc; g.font = `700 ${n > 99 ? 9 : 11}px system-ui`; g.textAlign = 'center'; g.textBaseline = 'middle';
    g.fillText(n > 999 ? '999+' : String(n), 0, -h * 0.72); g.restore();
    p.hit = [p.x, p.y - h * 0.6, Math.max(16, w)];
  }
  // Datum unter den größten Pins, wenn Platz ist
  g.font = '600 10.5px system-ui'; g.textAlign = 'center'; g.textBaseline = 'alphabetic'; const usedL = [];
  for (const p of map.pins.slice(0, 18)) {
    const ds = p.items.map((m) => m.day).sort(); const a = ds[0], b = ds[ds.length - 1];
    const lbl = a.slice(0, 7) === b.slice(0, 7) ? `${C.MON_SHORT[+a.slice(5, 7) - 1]} ${a.slice(0, 4)}` : a.slice(0, 4) === b.slice(0, 4) ? a.slice(0, 4) : `${a.slice(0, 4)}–${b.slice(2, 4)}`;
    const tw = g.measureText(lbl).width + 10; if (usedL.some((u) => Math.abs(u[0] - p.x) < (u[2] + tw) / 2 && Math.abs(u[1] - p.y) < 16)) continue; usedL.push([p.x, p.y, tw]);
    g.fillStyle = map.online ? 'rgba(255,255,255,.9)' : bg; g.fillRect(p.x - tw / 2, p.y + 3, tw, 15); g.fillStyle = map.online ? '#111' : fg; g.fillText(lbl, p.x, p.y + 14);
  }
  // Eigener Standort
  if (map.me) { const [x, y] = t2(map.me[0], map.me[1], z); const px = ox + x * Sz, py = oy + y * Sz; g.fillStyle = 'rgba(30,136,229,.18)'; g.beginPath(); g.arc(px, py, 20, 0, 7); g.fill(); g.fillStyle = '#1e88e5'; g.strokeStyle = '#fff'; g.lineWidth = 3; g.beginPath(); g.arc(px, py, 8, 0, 7); g.fill(); g.stroke(); }
  const [la0, lo0] = t2inv(map.cx - W / 2 / Sz, map.cy + H / 2 / Sz, z), [la1, lo1] = t2inv(map.cx + W / 2 / Sz, map.cy - H / 2 / Sz, z);
  const vis = G.filter((m) => m.lat >= la0 && m.lat <= la1 && m.lon >= lo0 && m.lon <= lo1).length;
  if ($('#mapinfo') && G.length) $('#mapinfo').textContent = `${nf(G.length)} ${t('mit Ort')} · ${nf(vis)} ${L(`im Ausschnitt`, `in view`)} · Zoom ${z} · ${L(`Pin anklicken für Details`, `click a pin for details`)}`;
  $('#mapattr').textContent = (map.online ? '© OpenStreetMap-Mitwirkende · ' : '') + 'Orte: GeoNames (CC BY 4.0)';
}
function mapZoom(d, mx, my) { const cv = $('#mapc'); const W = cv.clientWidth, H = cv.clientHeight; mx = mx == null ? W / 2 : mx; my = my == null ? H / 2 : my; const nz = Math.min(18, Math.max(3, map.z + d)); if (nz === map.z) return; const px = map.cx + (mx - W / 2) / 256, py = map.cy + (my - H / 2) / 256; const f = 2 ** (nz - map.z); map.cx = px * f - (mx - W / 2) / 256; map.cy = py * f - (my - H / 2) / 256; map.z = nz; drawMap(); }
(function mapEvents() {
  const cv = $('#mapc'); let pin = null, last = 0;
  cv.addEventListener('wheel', (e) => { e.preventDefault(); mapZoom(e.deltaY < 0 ? 1 : -1, e.offsetX, e.offsetY); }, { passive: false });
  cv.addEventListener('pointerdown', (e) => { cv.setPointerCapture(e.pointerId); map.drag = [e.clientX, e.clientY, map.cx, map.cy]; const now = Date.now(); if (e.pointerType === 'touch' && now - last < 300) openNear(e.offsetX, e.offsetY); last = now; });
  cv.addEventListener('pointermove', (e) => { if (!map.drag || pin) return; map.cx = map.drag[2] - (e.clientX - map.drag[0]) / 256; map.cy = map.drag[3] - (e.clientY - map.drag[1]) / 256; drawMap(); });
  cv.addEventListener('pointerup', (e) => { const d = map.drag; map.drag = null; if (d && Math.hypot(e.clientX - d[0], e.clientY - d[1]) < 5) pinAt(e.offsetX, e.offsetY); });
  cv.addEventListener('touchstart', (e) => { if (e.touches.length === 2) { map.drag = null; pin = Math.hypot(e.touches[0].clientX - e.touches[1].clientX, e.touches[0].clientY - e.touches[1].clientY); } }, { passive: true });
  cv.addEventListener('touchmove', (e) => { if (pin && e.touches.length === 2) { const d = Math.hypot(e.touches[0].clientX - e.touches[1].clientX, e.touches[0].clientY - e.touches[1].clientY); if (d / pin > 1.5) { mapZoom(1); pin = d; } else if (d / pin < 0.66) { mapZoom(-1); pin = d; } } }, { passive: true });
  cv.addEventListener('touchend', () => { pin = null; });
  cv.addEventListener('dblclick', (e) => openNear(e.offsetX, e.offsetY));
  addEventListener('resize', () => { if (S.view === 'map') drawMap(); buildScrub(); applyLook(); });
})();
function pinAt(x, y) {
  const p = (map.pins || []).find((q) => q.hit && Math.hypot(q.hit[0] - x, q.hit[1] - y) < q.hit[2]);
  if (!p) { if (map.sel) { map.sel = null; $('#mappin')?.remove(); drawMap(); } return; }
  map.sel = p.items[0].id; drawMap(); showPin(p.items);
}
function showPin(items) {
  const en = getLang() === 'en'; $('#mappin')?.remove();
  const ds = items.map((m) => m.day).sort(); const nV = items.filter((m) => m.t === 'v').length, nP = items.length - nV;
  const la = items.reduce((s, m) => s + m.lat, 0) / items.length, lo = items.reduce((s, m) => s + m.lon, 0) / items.length;
  const place = nearestCity(la, lo) || `${la.toFixed(3)}, ${lo.toFixed(3)}`;
  const days = new Set(ds).size;
  const el = document.createElement('div'); el.id = 'mappin';
  el.innerHTML = `<button class="ib x" data-act="pinclose">${svg('close')}</button><h3>${svg('pin')} ${esc(place)}</h3>
    <div class="muted">${C.fmtRange(ds[0], ds[ds.length - 1])} · ${days} ${days === 1 ? (L(`Tag`, `day`)) : (L(`Tage`, `days`))}</div>
    <div class="kp"><span><b>${nf(nP)}</b> ${t('Fotos')}</span><span><b>${nf(nV)}</b> Videos</span>${items.some((m) => m.o) ? `<span><b>${nf(items.filter((m) => m.o).length)}</b> Sticker</span>` : ''}</div>
    <div class="strip"></div><div class="row"><button class="btn pri" data-act="pinopen">${t('Alle ansehen')}</button><button class="btn" data-act="pinzoom">＋ Zoom</button></div>`;
  const st = $('.strip', el); const sorted = items.slice().sort((a, b) => (a.d < b.d ? 1 : -1));
  for (const m of sorted.slice(0, 24)) { const tl = tileEl(m, sorted); st.appendChild(tl); }
  el._items = sorted; $('#mapc').parentElement.appendChild(el); $$('.tile', el).forEach(loadTile);
}
async function myLocation() {
  const go = (la, lo) => { map.me = [la, lo]; map.z = Math.max(map.z, 11); [map.cx, map.cy] = t2(la, lo, map.z); drawMap(); };
  const pos = await new Promise((res) => { if (!navigator.geolocation) return res(null); navigator.geolocation.getCurrentPosition((p) => res(p.coords), () => res(null), { timeout: 7000, maximumAge: 600000 }); });
  if (pos) return go(pos.latitude, pos.longitude);
  if (S.settings.home) { toast(`${t('Mein Standort')}: ${S.settings.home[2]}`); return go(S.settings.home[0], S.settings.home[1]); }
  homeDialog(go);
}
function homeDialog(go) {
  loadCities(); const en = getLang() === 'en';
  const md = modal(`<h2>${t('Heimatort festlegen')}</h2><p class="muted">${L(`Windows hat keinen Standort geliefert. Wähle einmal deinen Ort – er wird nur auf diesem PC gespeichert.`, `Windows did not share a location. Pick your town once – it is only stored on this PC.`)}</p><input id="homeq" placeholder="${t('Ort suchen …')}" style="width:100%"><div id="homel" class="list" style="max-height:260px;overflow:auto;margin-top:8px"></div>`);
  const q = $('#homeq', md), l = $('#homel', md); q.focus();
  q.oninput = () => { const s = q.value.trim().toLowerCase(); if (s.length < 2 || !map.cities) { l.innerHTML = ''; return; } const hits = map.cities.filter((c) => c[0].toLowerCase().startsWith(s)).slice(0, 12); l.innerHTML = hits.map((c, i) => `<div class="li2" data-i="${i}" style="padding:8px;cursor:pointer;border-bottom:1px solid var(--line)">${esc(c[0])} <small class="muted">${c[1].toFixed(2)}, ${c[2].toFixed(2)}</small></div>`).join(''); l._hits = hits; };
  l.onclick = async (e) => { const r = e.target.closest('[data-i]'); if (!r) return; const c = l._hits[+r.dataset.i]; await setSetting({ home: [c[1], c[2], c[0]] }); md.remove(); go(c[1], c[2]); };
}
function openNear(ox, oy) {
  const cv = $('#mapc'); const W = cv.clientWidth, H = cv.clientHeight; const [la, lo] = t2inv(map.cx + (ox - W / 2) / 256, map.cy + (oy - H / 2) / 256, map.z);
  const rad = 0.02 * 2 ** (12 - map.z); const near = geo().filter((m) => Math.abs(m.lat - la) < rad && Math.abs(m.lon - lo) < rad * 1.5);
  if (!near.length) return toast(L(`Hier gibt es keine Snaps`, `No snaps here`)); openLb(near, near[0]);
}
function drawMini(cv, m0) {
  if (!cv) return; const W = cv.clientWidth, H = cv.clientHeight; cv.width = W * 2; cv.height = H * 2; const g = cv.getContext('2d'); g.scale(2, 2);
  const css = getComputedStyle(document.documentElement); g.fillStyle = css.getPropertyValue('--panel2'); g.fillRect(0, 0, W, H);
  const z = 12; const [cx, cy] = t2(m0.lat, m0.lon, z); g.fillStyle = css.getPropertyValue('--acc'); g.globalAlpha = 0.35;
  for (const m of geo()) { const [x, y] = t2(m.lat, m.lon, z); const px = W / 2 + (x - cx) * 256, py = H / 2 + (y - cy) * 256; if (px < 0 || px > W || py < 0 || py > H) continue; g.beginPath(); g.arc(px, py, 2, 0, 7); g.fill(); }
  g.globalAlpha = 1; g.font = '11px system-ui'; g.textAlign = 'center'; g.fillStyle = css.getPropertyValue('--fg');
  if (map.cities) for (const c of map.cities) { if (c[3] < 3000) break; const [x, y] = t2(c[1], c[2], z); const px = W / 2 + (x - cx) * 256, py = H / 2 + (y - cy) * 256; if (px < 10 || px > W - 10 || py < 10 || py > H - 6) continue; g.fillText(c[0], px, py); }
  g.fillStyle = '#ff4040'; g.beginPath(); g.arc(W / 2, H / 2, 6, 0, 7); g.fill(); g.strokeStyle = '#fff'; g.lineWidth = 2; g.stroke();
}

// ---------------- Alben ----------------
function renderAlbums() {
  const el = $('#albums'); const items = S.index ? S.index.items : [];
  const by = new Map(); for (const m of items) if (m.album) (by.get(m.album) || by.set(m.album, []).get(m.album)).push(m);
  const albums = [...by.entries()].map(([n, ms]) => ({ n, ms, from: ms[ms.length - 1].day, to: ms[0].day })).sort((a, b) => (a.to < b.to ? 1 : -1));
  const mine = `<h3 class="s">★ ${t('Meine Alben')}</h3><div class="albums ualbums"><div class="album newalb" data-act="ualnew"><div class="cv"><span>＋</span></div><b>${t('Neues Album')}</b><small>${t('Bilder auswählen und hinzufügen')}</small></div>${S.albums.map((a) => `<div class="album" data-act="ualbum" data-id="${a.id}"><div class="cv" data-cv="${a.id}"></div><b>${esc(a.name)}</b><small>${t('{0} Elemente', nf(a.items.filter((id) => byId.has(id)).length))}</small><button class="ib almenu" data-act="ualmenu" data-id="${a.id}" title="${t('Mehr')}">⋮</button></div>`).join('')}</div><h3 class="s">${t('Aus deinen Ordnern')}</h3>`;
  el.innerHTML = `<h1 class="v">${t('Alben')}</h1>${mine}<p class="sub">${albums.length ? `${albums.length} · ${L(`aus deinen Ordnernamen`, `from your folder names`)}` : L(`Keine benannten Ordner – Alben entstehen aus Ordnernamen wie „Urlaub am Gardasee (Juli 2019)“.`, `No named folders in this library – albums come from folder names like “Holiday Lake Garda (July 2019)”.`)}</p><div class="albums"></div>`;
  for (const a of albums) {
    const e = document.createElement('div'); e.className = 'album'; e.innerHTML = `<div class="cv"></div><b>${esc(a.n)}</b><small>${nf(a.ms.length)} · ${C.fmtRange(a.from, a.to)}</small>`;
    const tl = tileEl(a.ms[0], a.ms); tl.style.aspectRatio = 'auto'; tl.style.height = '100%'; tl.style.pointerEvents = 'none'; $('.cv', e).appendChild(tl); loadTile(tl);
    e.onclick = (ev) => { ev.stopPropagation(); S.filt.album = a.n; S.filt.ualbum = null; buildChrome(); applyFilter(); showView('feed'); $('#v-feed').scrollTop = 0; };
    $('.albums:not(.ualbums)', el).appendChild(e);
  }
  for (const a of S.albums) { const cv = $(`[data-cv="${a.id}"]`, el); const first = a.items.map((id) => byId.get(id)).find(Boolean); if (cv && first) { const tl = tileEl(first, [first]); tl.style.aspectRatio = 'auto'; tl.style.height = '100%'; tl.style.pointerEvents = 'none'; cv.appendChild(tl); loadTile(tl); } }
}

// ---------------- Datum prüfen ----------------
let checkTab = 'none';
async function renderCheck() {
  const el = $('#check'); const items = S.index ? S.index.items : [];
  const groups = { none: items.filter((m) => m.c === 'none'), folder: items.filter((m) => m.c === 'folder'), flagged: items.filter((m) => m.c === 'flagged') };
  const native = A.mode === 'native' && S.lib !== A.DEMO_ID;
  const prop = native ? new Map(((await A.repairList(S.lib)) || []).map((x) => [x.id, x.p])) : new Map();
  const list = groups[checkTab];
  el.innerHTML = `<h1 class="v">${t('Prüfen')}</h1><p class="sub">${L(`Fotos, deren Datum fehlt oder nicht zum Ordnernamen passt. Ohne dich wird nichts verändert.`, `Photos whose date is missing or doesn’t match the folder name. Nothing is changed without you.`)}</p>
  <div class="kpis"><div class="kpi"><div class="v">${nf(groups.none.length)}</div><div class="l">${t('Kein Datum')}</div></div><div class="kpi"><div class="v">${nf(groups.folder.length)}</div><div class="l">${t('Passt nicht zum Ordner')}</div></div><div class="kpi"><div class="v">${nf(groups.flagged.length)}</div><div class="l">${t('Ordner „Datum passt nicht“')}</div></div><div class="kpi"><div class="v">${nf(prop.size)}</div><div class="l">${L(`reparierbar (JPG)`, `repairable (JPG)`)}</div></div></div>
  <div class="row">${native ? `<button class="btn pri" data-act="repair" ${prop.size ? '' : 'disabled'}>🛠 ${t('Reparieren')} (${nf([...prop.keys()].length)}) ${premium() ? '' : '· PRO'}</button><button class="btn" data-act="sortcopy">📂 ${t('Sortiert kopieren')} ${premium() ? '' : '· PRO'}</button><button class="btn" data-act="dupes">🧬 ${t('Duplikate finden')} ${premium() ? '' : '· PRO'}</button>` : `<span class="muted">${L(`Reparieren, sortiert kopieren und Duplikate gibt es in der Desktop-App.`, `Repair, sorted copy and duplicates are available in the desktop app.`)}</span>`}<span class="muted" id="jobprog"></span></div>
  <div class="tabs">${[['none', t('Kein Datum')], ['folder', t('Passt nicht zum Ordner')], ['flagged', t('Ordner „Datum passt nicht“')]].map(([k, l]) => `<span class="chip ${checkTab === k ? 'on' : ''}" data-act="checktab" data-k="${k}">${l} (${nf(groups[k].length)})</span>`).join('')}</div>
  <div class="list" id="clist"></div>`;
  const host = $('#clist');
  if (!list.length) host.innerHTML = `<div class="empty">✓ ${L(`Hier ist alles in Ordnung.`, `All good here.`)}</div>`;
  for (const m of list.slice(0, 400)) {
    const p = prop.get(m.id); const row = document.createElement('div'); row.className = 'li';
    row.innerHTML = `<div></div><div><b>${esc(m.rel.split('/').pop())}</b><small>${esc(m.rel.split('/').slice(0, -1).join(' / '))}</small><small>${m.src === 'mtime' ? (L(`Dateidatum `, `File date `)) : m.src === 'folder' ? (L(`Geschätzt `, `Estimated `)) : ''}${fmtDay(m.day)} ${fmtTime(m)}${m.cr ? ' · ' + (L(`Ordner: `, `folder: `)) + C.fmtRange(m.cr[0], m.cr[1]) : ''}</small>${p ? `<small style="color:var(--acc)">→ ${fmtDay(p.date.slice(0, 10))} (${esc(p.why)})</small>` : ''}</div><div></div>`;
    const tl = tileEl(m, list); row.firstChild.appendChild(tl); loadTile(tl); host.appendChild(row);
  }
  if (list.length > 400) host.insertAdjacentHTML('beforeend', `<p class="muted">+ ${nf(list.length - 400)} …</p>`);
}
async function doRepair() {
  if (!premium()) return premiumNeeded('repair');
  const lst = (await A.repairList(S.lib)) || []; if (!lst.length) return;
  const m = modal(`<h2>${t('Reparieren')}</h2><p>${L(`Schreibt das Aufnahmedatum in {0} JPG-Dateien. Vorher wird von jeder Datei eine Sicherung angelegt, das Dateidatum bleibt gleich.`, `Writes the capture date into {0} JPG files. A backup copy of each file is saved first, the file date stays the same.`, nf(lst.length))}</p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="go">${t('Reparieren')}</button></div>`);
  $('#go', m).onclick = async () => { $('#go', m).disabled = true; $('#go', m).textContent = '…'; const r = await A.repair(S.lib, lst.map((x) => x.id)); m.remove(); if (r.error === 'premium') return premiumNeeded('repair'); toast(`✓ ${nf(r.ok)} ${L(`repariert`, `repaired`)}${r.fail ? ' · ' + r.fail + ' Fehler' : ''}`); S.index = await A.index(S.lib); await openLib(S.lib); showView('check'); };
}
async function doSortCopy() {
  if (!premium()) return premiumNeeded('sortcopy');
  toast(L(`Zielordner wählen …`, `Choose the target folder …`));
  const ids = S.filt.q || S.filt.types.size || S.filt.album ? S.list.map((m) => m.id) : null;
  const r = await A.sortCopy(S.lib, ids, getLang()); if (!r || r.canceled) return; if (r.error === 'premium') return premiumNeeded('sortcopy');
  modal(`<h2>✓ ${t('Sortiert kopieren')}</h2><p>${nf(r.copied)} ${L(`kopiert`, `copied`)} · ${nf(r.skipped)} ${L(`schon vorhanden`, `already there`)}${r.failed ? ' · ' + r.failed + ' Fehler' : ''}</p><p class="muted"><code>${esc(r.target)}</code></p><div class="row" style="justify-content:flex-end"><button class="btn pri" data-act="closemodal">OK</button></div>`); confetti();
}
async function doDupes() {
  if (!premium()) return premiumNeeded('duplicates');
  toast(L(`Suche Duplikate …`, `Searching duplicates …`));
  const groups = await A.duplicates(S.lib); if (groups.error) return premiumNeeded('duplicates');
  const all = groups.flatMap((g) => g.slice(1)).map((id) => byId.get(id)).filter(Boolean);
  if (!all.length) return toast(L(`Keine Duplikate gefunden.`, `No duplicates found.`));
  const m = modal(`<h2>🧬 ${nf(groups.length)} ${L(`Gruppen mit Duplikaten`, `groups of duplicates`)}</h2><p class="muted">${L(`{0} überzählige Kopien. Snap Chronik löscht nichts – über „Im Ordner zeigen“ kannst du selbst aufräumen.`, `{0} extra copies. Snap Chronik deletes nothing – use “Show in folder”.`, nf(all.length))}</p><div class="list" id="dl" style="max-height:50vh;overflow:auto"></div><div class="row" style="justify-content:flex-end;margin-top:12px"><button class="btn pri" data-act="closemodal">OK</button></div>`);
  for (const g of groups.slice(0, 200)) { const ms = g.map((id) => byId.get(id)).filter(Boolean); const row = document.createElement('div'); row.className = 'li'; row.innerHTML = `<div></div><div>${ms.map((x) => `<small>${esc(x.rel)}</small>`).join('')}</div><button class="btn" data-act="showfile2" data-id="${ms[1] ? ms[1].id : ms[0].id}">${svg('folder')}</button>`; const tl = tileEl(ms[0], ms); row.firstChild.appendChild(tl); loadTile(tl); $('#dl', m).appendChild(row); }
}

// ---------------- Statistik ----------------
function renderStats() {
  const el = $('#stats'); const items = S.index ? S.index.items : []; if (!items.length) { el.innerHTML = ''; return; }
  const v = items.filter((m) => m.t === 'v').length; const days = new Set(items.map((m) => m.day)).size;
  const byY = {}; const byWd = new Array(7).fill(0); const byH = new Array(24).fill(0); const heat = {};
  for (const m of items) { const y = m.day.slice(0, 4); byY[y] = (byY[y] || 0) + 1; byWd[(m.dt.getDay() + 6) % 7]++; byH[+m.d.slice(11, 13)]++; (heat[y] = heat[y] || new Array(12).fill(0))[+m.day.slice(5, 7) - 1]++; }
  const src = items.reduce((a, m) => ((a[m.src] = (a[m.src] || 0) + 1), a), {});
  const bars = (obj, labels) => { const vals = Object.values(obj); const mx = Math.max(1, ...vals); return `<div class="bars">${Object.keys(obj).map((k, i) => `<div class="b"><em>${nf(obj[k])}</em><i style="height:${(obj[k] / mx) * 100}%;animation-delay:${i * 0.03}s"></i><span>${labels ? labels[i] : k}</span></div>`).join('')}</div>`; };
  const hmax = Math.max(1, ...Object.values(heat).flat());
  const wdl = wdShort();
  const charts = `<div class="charts">
    <div class="chart"><h4>${L(`Pro Jahr`, `Per year`)}</h4>${bars(Object.fromEntries(Object.entries(byY).sort()))}</div>
    <div class="chart"><h4>${L(`Monate (Wärmebild)`, `Months (heat map)`)}</h4><div class="heat"><span></span>${C.MON_SHORT.map((m) => `<span>${m.slice(0, 3)}</span>`).join('')}${Object.keys(heat).sort().reverse().map((y) => `<span>${y}</span>${heat[y].map((n) => `<i style="opacity:${n ? 0.15 + 0.85 * (n / hmax) : 0.05}" title="${n}"></i>`).join('')}`).join('')}</div></div>
    <div class="chart"><h4>${L(`Wochentag`, `Weekday`)}</h4>${bars(Object.fromEntries(byWd.map((n, i) => [i, n])), wdl)}</div>
    <div class="chart"><h4>${L(`Tageszeit`, `Time of day`)}</h4>${bars(Object.fromEntries(byH.map((n, i) => [i, n])), byH.map((_, i) => (i % 3 ? '' : i + 'h')))}</div>
    <div class="chart"><h4>${L(`Datumsquelle`, `Date source`)}</h4>${bars(src)}</div></div>`;
  el.innerHTML = `<h1 class="v">${t('Statistik')}</h1><p class="sub">${esc(S.libs.find((l) => l.id === S.lib)?.name || 'Demo')}</p>
  <div class="kpis"><div class="kpi"><div class="v" data-count="${items.length}">0</div><div class="l">${t('Erinnerungen')}</div></div><div class="kpi"><div class="v">${nf(items.length - v)}</div><div class="l">${t('Fotos')}</div></div><div class="kpi"><div class="v">${nf(v)}</div><div class="l">Videos</div></div><div class="kpi"><div class="v">${nf(days)}</div><div class="l">${L(`Tage mit Fotos`, `days with photos`)}</div></div><div class="kpi"><div class="v">${nf(items.filter((m) => m.lat != null).length)}</div><div class="l">${t('mit Ort')}</div></div><div class="kpi"><div class="v">${(items.length / days).toFixed(1)}</div><div class="l">${L(`pro aktivem Tag`, `per active day`)}</div></div></div>
  ${premium() ? charts : `<div class="lockbox"><div class="blurred">${charts}</div><div class="cta"><div class="card" style="text-align:center"><h3 style="margin-top:0">📊 ${L(`Alle Diagramme mit Premium`, `All charts with Premium`)}</h3><button class="btn pri" data-act="view" data-v="shop">${t('Premium freischalten')}</button></div></div></div>`}`;
  $$('#stats [data-count]').forEach((e) => countUp(e, +e.dataset.count));
}

// ---------------- Snapchat-Daten ----------------
let snapCache = null;
async function renderSnap() {
  const el = $('#snap'); el.innerHTML = `<p class="muted">…</p>`;
  if (!snapCache || snapCache.lib !== S.lib) snapCache = { lib: S.lib, d: await A.snapData(S.lib) };
  const d = snapCache.d; if (!d) { el.innerHTML = `<div class="empty">${L(`In dieser Bibliothek gibt es keine Snapchat-Daten.`, `No Snapchat data in this library.`)}</div>`; return; }
  const loc = (s) => (s ? new Date(String(s).replace(' UTC', 'Z').replace(' ', 'T')).toLocaleString(getLocale(), { dateStyle: 'medium', timeStyle: 'short' }) : '');
  const bi = (d.account && d.account['Basic Information']) || {}; const rk = (d.ranking && d.ranking.Statistics) || {};
  const fr = d.friends || {}; const chats = d.chats || {}; const nChat = Object.values(chats).reduce((a, v) => a + (v.length || 0), 0);
  let h = `<h1 class="v">${t('Snapchat-Daten')}</h1><p class="sub">${L(`Alles, was Snapchat über dich gespeichert hat – aus deinem Export.`, `Everything Snapchat stored about you, from your export.`)}</p>
  <div class="kpis"><div class="kpi"><div class="v">${esc(String(rk.Snapscore || '–').split('.')[0])}</div><div class="l">Snapscore</div></div><div class="kpi"><div class="v">${nf((fr.Friends || []).length)}</div><div class="l">${L(`Freunde`, `Friends`)}</div></div><div class="kpi"><div class="v">${nf(nChat)}</div><div class="l">Chat</div></div><div class="kpi"><div class="v">${esc(bi['Creation Date'] ? loc(bi['Creation Date']).split(',')[0] : '–')}</div><div class="l">${L(`Konto erstellt`, `Account created`)}</div></div></div>`;
  h += `<div class="charts"><div class="chart"><h4>${L(`Konto`, `Account`)}</h4><table class="tb">${Object.entries(bi).filter(([k]) => !/IP|Phone/i.test(k)).map(([k, v]) => `<tr><td class="muted">${esc(k)}</td><td>${esc(/Date|Active/.test(k) ? loc(v) : v)}</td></tr>`).join('')}</table></div>`;
  const prof = d.profile || {}; if (prof['Interest Categories'] || prof['Breakdown of Time Spent on App']) h += `<div class="chart"><h4>${L(`Was Snapchat über dich ableitet`, `What Snapchat thinks about you`)}</h4><p class="tags">${[...(prof['Interest Categories'] || []), ...(prof['Content Categories'] || []).slice(0, 30)].map((x) => `<span>${esc(x)}</span>`).join('')}</p><p class="muted" style="font-size:12.5px">${(prof['Breakdown of Time Spent on App'] || []).map(esc).join(' · ')}</p></div>`;
  h += '</div>';
  const friends = fr.Friends || []; if (friends.length) h += `<h3 class="s">${L(`Freunde`, `Friends`)} (${friends.length})</h3><div class="card"><table class="tb"><tr><th>Name</th><th>Username</th><th>${L(`Seit`, `Since`)}</th></tr>${friends.map((f) => `<tr><td>${esc(f['Display Name'])}</td><td class="muted">${esc(f.Username)}</td><td>${esc(loc(f['Creation Timestamp']).split(',')[0])}</td></tr>`).join('')}</table></div>`;
  const conv = Object.entries(chats).sort((a, b) => b[1].length - a[1].length);
  if (conv.length) {
    h += `<h3 class="s">Chats (${nChat})</h3><div class="tabs">${conv.map(([u, m], i) => `<span class="chip ${i === 0 ? 'on' : ''}" data-act="chat" data-u="${esc(u)}">${esc(u)} · ${m.length}</span>`).join('')}</div><div class="card"><div class="msgs" id="msgs"></div></div>`;
  }
  el.innerHTML = h; if (conv.length) showChat(conv[0][0]);
}
function showChat(u) {
  const msgs = (snapCache.d.chats[u] || []).slice().sort((a, b) => (a.Created < b.Created ? -1 : 1));
  const lab = { MEDIA: '📎', NOTE: '🎤', SHARE: '🔗', STICKER: 'Sticker', LOCATION: '📍' };
  $('#msgs').innerHTML = msgs.map((m) => `<div class="msg ${m.IsSender ? 'me' : ''}"><div class="b">${m.Content ? esc(m.Content) : `<i>${esc(lab[m['Media Type']] || m['Media Type'])}</i>`}</div><div class="t">${m.IsSender ? (L(`Ich`, `Me`)) : esc(m.From)} · ${esc(String(m.Created).slice(0, 16))}</div></div>`).join('');
  $$('#snap [data-act=chat]').forEach((c) => c.classList.toggle('on', c.dataset.u === u));
}

// ---------------- 1.2.0: Social-Daten (Instagram, Facebook, Snapchat) ----------------
const soc = { lib: null, d: null, ei: 0, tab: 'overview', list: 'followers', q: '', sec: null, thread: null, cmp: null, busy: false };
const BRAND = {
  insta: { name: 'Instagram', grad: 'linear-gradient(120deg,#833AB4,#E1306C 55%,#F77737)', fg: '#fff', acc: '#E1306C', ico: '📸' },
  fb: { name: 'Facebook', grad: 'linear-gradient(120deg,#1877F2,#0A4FB5)', fg: '#fff', acc: '#1877F2', ico: '👥' },
  snap: { name: 'Snapchat', grad: 'linear-gradient(120deg,#FFFC00,#FFD400)', fg: '#111', acc: '#E6C200', ico: '👻' },
};
const PEOPLE_L = {
  followers: ['Follower', 'Followers'], following: ['Gefolgt', 'Following'], notBack: ['Folgen dir nicht zurück', "Don't follow you back"], fans: ['Du folgst nicht zurück', "You don't follow back"],
  friends: ['Freunde', 'Friends'], removedFriends: ['Entfernte Freunde', 'Removed friends'], closeFriends: ['Enge Freunde', 'Close friends'], unfollowedByMe: ['Kürzlich entfolgt (von dir)', 'Recently unfollowed (by you)'],
  blocked: ['Blockiert', 'Blocked'], pending: ['Offene Anfragen', 'Pending requests'], requests: ['Anfragen', 'Requests'], sentRequests: ['Gesendete Anfragen', 'Sent requests'], receivedRequests: ['Erhaltene Anfragen', 'Received requests'], rejectedRequests: ['Abgelehnte Anfragen', 'Rejected requests'],
  newFollowers: ['Neue Follower', 'New followers'], lostFollowers: ['Entfolgt (seit letztem Export)', 'Unfollowed you (since last export)'], newFriends: ['Neue Freunde', 'New friends'], lostFriends: ['Nicht mehr befreundet', 'No longer friends'],
};
const pl = (k) => (PEOPLE_L[k] ? L(PEOPLE_L[k][0], PEOPLE_L[k][1]) : k);
const fmtD = (ms, time) => (ms ? new Date(ms).toLocaleString(getLocale(), time ? { dateStyle: 'medium', timeStyle: 'short' } : { dateStyle: 'medium' }) : '');
function socPeople(x) {
  const P = { ...(x.people || {}) };
  if (P.followers && P.following) { const fs = new Set(P.followers.map((p) => p.n.toLowerCase())), fg = new Set(P.following.map((p) => p.n.toLowerCase())); P.notBack = P.following.filter((p) => !fs.has(p.n.toLowerCase())); P.fans = P.followers.filter((p) => !fg.has(p.n.toLowerCase())); }
  if (soc.cmp && soc.cmp.prev) { const c = soc.cmp; const m = (arr) => arr.map((n) => ({ n, t: null })); if (c.followers) { P.newFollowers = m(c.followers.added); P.lostFollowers = m(c.followers.removed); } if (c.friends && (c.friends.added.length || c.friends.removed.length)) { P.newFriends = m(c.friends.added); P.lostFriends = m(c.friends.removed); } }
  return P;
}
async function renderSocial(force) {
  const el = $('#social'); const en = getLang() === 'en';
  if (!S.lib) { el.innerHTML = `<div class="empty">${t('Öffne zuerst eine Bibliothek.')}</div>`; return; }
  if (soc.lib !== S.lib || force) {
    el.innerHTML = `<h1 class="v">${t('Social-Daten')}</h1><div class="card"><div class="spin"></div> ${t('Export wird gelesen …')}</div>`;
    soc.lib = S.lib; soc.d = await A.socialData(S.lib, force); soc.ei = 0; soc.tab = 'overview'; soc.sec = null; soc.thread = null; soc.cmp = null; soc.list = null;
  }
  const d = soc.d; const exps = (d && d.exports) || [];
  if (!exps.length) {
    el.innerHTML = `<h1 class="v">${t('Social-Daten')}</h1><p class="sub">${t('Instagram, Facebook und Snapchat – alles, was in deinem Export steckt.')}</p>
    <div class="card"><h3 style="margin-top:0">${t('In dieser Bibliothek ist noch kein Export.')}</h3><p>${t('So bekommst du deine Daten:')}</p><ol class="muted" style="line-height:1.7">
    <li><b>Instagram</b>: ${t('Kontenübersicht → Deine Informationen und Berechtigungen → Deine Informationen herunterladen (HTML oder JSON, „Gesamter Zeitraum“).')}</li>
    <li><b>Facebook</b>: ${t('Einstellungen → Kontenübersicht → Deine Informationen herunterladen.')}</li>
    <li><b>Snapchat</b>: ${t('Einstellungen → Meine Daten → Export anfordern.')}</li></ol>
    <p>${t('ZIP entpacken und den Ordner mit „Ordner hinzufügen“ öffnen. Fotos und Videos landen in der Chronik, alles andere hier.')}</p><button class="btn pri" data-act="addlib">${t('Ordner hinzufügen')}</button></div>`;
    return;
  }
  const x = exps[soc.ei] || exps[0]; const B = BRAND[x.platform] || BRAND.insta; const P = socPeople(x); const c = x.counts || {};
  if (!soc.list) soc.list = Object.keys(P).find((k) => P[k].length) || 'followers';
  if (soc.cmp === null && A.mode === 'native' && x.owner != null && !x.error) { soc.cmp = {}; A.socialCompare(x.platform + ':' + (x.owner || '').toLowerCase(), x.exportedAt).then((r) => { if (r && !r.error && soc.d === d) { soc.cmp = r; if (r.prev) renderSocial(); } }); }
  const k = (v, l) => `<div class="kpi"><div class="v" data-count="${v || 0}">0</div><div class="l">${l}</div></div>`;
  let h = `<h1 class="v">${t('Social-Daten')}</h1><div class="tabs">${exps.map((e, i) => `<span class="chip ${i === soc.ei ? 'on' : ''}" data-act="socexp" data-i="${i}">${(BRAND[e.platform] || {}).ico || ''} ${esc((BRAND[e.platform] || {}).name || e.platform)}${e.owner ? ' · ' + esc(e.owner) : ''}</span>`).join('')}</div>
  <div class="sochero" style="background:${B.grad};color:${B.fg}"><div class="sh"></div>${A.mode === 'native' && S.lib !== A.DEMO_ID ? `<button class="rf" data-act="socrefresh" title="${t('Neu einlesen')}">↻</button>` : ''}<div style="font-size:13px;opacity:.85">${B.ico} ${B.name}${x.exportedAt ? ' · ' + t('Export vom {0}', fmtD(x.exportedAt)) : ''}</div><h2>${esc(x.owner || B.name)}</h2><div style="font-size:13px;opacity:.85">${esc(x.dir)}</div></div>`;
  if (x.error) { el.innerHTML = h + `<div class="card" style="border-color:#e55">${esc(x.error)}</div>`; return; }
  h += `<div class="kpis">${P.followers ? k(P.followers.length, pl('followers')) : ''}${P.following ? k(P.following.length, pl('following')) : ''}${P.friends ? k(P.friends.length, pl('friends')) : ''}${P.notBack ? k(P.notBack.length, pl('notBack')) : ''}${k(c.chats, 'Chats')}${k(c.messages, t('Nachrichten'))}${c.comments != null ? k(c.comments, t('Kommentare')) : ''}${c.likes != null ? k(c.likes, t('Gefällt mir')) : ''}${c.posts ? k(c.posts, t('Beiträge')) : ''}${c.advertisers ? k(c.advertisers, t('Werbetreibende')) : ''}</div>`;
  const tabs = [['overview', t('Überblick')], ['people', t('Personen')], ['chats', 'Chats'], ['all', t('Alle Daten')]];
  h += `<div class="tabs soctabs">${tabs.map(([kk, l]) => `<span class="chip ${soc.tab === kk ? 'on' : ''}" data-act="soctab" data-k="${kk}">${l}</span>`).join('')}</div>`;
  let body = '';
  if (soc.tab === 'overview') {
    const byY = {}; for (const p of P.followers || P.friends || []) if (p.t) { const y = new Date(p.t).getFullYear(); byY[y] = (byY[y] || 0) + 1; }
    const bars = (obj) => { const ks = Object.keys(obj).sort(); const mx = Math.max(1, ...ks.map((q) => obj[q])); return `<div class="bars">${ks.map((q, i) => `<div class="b"><em>${nf(obj[q])}</em><i style="height:${(obj[q] / mx) * 100}%;animation-delay:${i * 0.03}s;background:${B.acc}"></i><span>${q}</span></div>`).join('')}</div>`; };
    const cmp = soc.cmp && soc.cmp.prev ? `<div class="chart"><h4>${t('Seit dem letzten Export ({0})', fmtD(soc.cmp.prev))}</h4><table class="tb">${['newFollowers', 'lostFollowers', 'newFriends', 'lostFriends'].filter((q) => P[q]).map((q) => `<tr><td>${pl(q)}</td><td><a href="#" data-act="soclist" data-k="${q}"><b>${nf(P[q].length)}</b></a></td></tr>`).join('')}</table></div>`
      : `<div class="chart"><h4>${t('Wer hat dir entfolgt?')}</h4><p class="muted" style="font-size:13px">${t('Snap Chronik merkt sich die Listen jedes Exports (nur auf deinem PC). Lade in ein paar Wochen einen neuen Export herunter – dann siehst du hier, wer neu ist und wer dir entfolgt ist.')}</p></div>`;
    body = `<div class="charts">${Object.keys(byY).length ? `<div class="chart"><h4>${P.followers ? t('Neue Follower pro Jahr') : t('Neue Freunde pro Jahr')}</h4>${bars(byY)}</div>` : ''}${cmp}
      <div class="chart"><h4>${t('Listen')}</h4><table class="tb">${Object.keys(P).filter((q) => P[q].length).map((q) => `<tr><td>${pl(q)}</td><td style="text-align:right"><a href="#" data-act="soclist" data-k="${q}"><b>${nf(P[q].length)}</b></a></td></tr>`).join('')}</table></div>
      <div class="chart"><h4>${t('Aktivität')}</h4><table class="tb">${Object.entries(c).filter(([, v]) => v).map(([q, v]) => `<tr><td>${esc({ messages: t('Nachrichten'), chats: 'Chats', likes: t('Gefällt mir'), comments: t('Kommentare'), posts: t('Beiträge'), stories: 'Storys', searches: t('Suchen'), logins: t('Anmeldungen'), advertisers: t('Werbetreibende'), adTopics: t('Werbe-Interessen'), snaps: 'Snaps', locations: t('Standorte') }[q] || q)}</td><td style="text-align:right"><b>${nf(v)}</b></td></tr>`).join('')}</table></div></div>`;
  } else if (soc.tab === 'people') {
    const L = (P[soc.list] || []).filter((p) => !soc.q || p.n.toLowerCase().includes(soc.q.toLowerCase()));
    body = `<div class="tabs">${Object.keys(P).filter((q) => P[q].length).map((q) => `<span class="chip ${soc.list === q ? 'on' : ''}" data-act="soclist" data-k="${q}">${pl(q)} · ${nf(P[q].length)}</span>`).join('')}</div>
      <div class="row" style="gap:8px;margin-bottom:10px"><input type="text" id="socq" placeholder="${t('Name suchen …')}" value="${esc(soc.q)}" style="flex:1"><button class="btn" data-act="soccsv">CSV</button></div>
      <div class="card"><table class="tb"><tr><th>#</th><th>Name</th><th>${t('Seit')}</th><th></th></tr>${L.slice(0, 2000).map((p, i) => `<tr><td class="muted">${i + 1}</td><td>${esc(p.n)}${p.d && p.d !== p.n ? ` <span class="muted">${esc(p.d)}</span>` : ''}</td><td class="muted">${fmtD(p.t)}</td><td>${x.platform === 'insta' && /^[\w.]+$/.test(p.n) ? `<a href="#" data-act="soclink" data-u="https://www.instagram.com/${esc(p.n)}">↗</a>` : ''}</td></tr>`).join('')}</table>${L.length > 2000 ? `<p class="muted">… ${nf(L.length - 2000)} ${t('weitere (CSV enthält alle)')}</p>` : ''}</div>`;
  } else if (soc.tab === 'chats') {
    const th = x.threads || [];
    body = th.length ? `<div class="socchat"><div class="thl">${th.map((q) => `<div class="th ${soc.thread && soc.thread.id === q.id ? 'on' : ''}" data-act="socthread" data-id="${esc(q.id)}"><b>${esc(q.title)}</b><small>${nf(q.n)} · ${fmtD(q.last)}</small></div>`).join('')}</div><div class="card msgs" id="socmsgs">${soc.thread ? socMsgs(x) : `<p class="muted">${t('Chat links auswählen.')}</p>`}</div></div>` : `<div class="empty">${t('Keine Chats im Export.')}</div>`;
  } else {
    const cats = {}; for (const s of x.sections || []) (cats[s.cat] ||= []).push(s);
    if (soc.sec) {
      const R = soc.sec.data; const rows = R ? R.rows.filter((r) => !soc.q || (r.title + ' ' + r.texts.join(' ')).toLowerCase().includes(soc.q.toLowerCase())) : [];
      body = `<div class="row" style="gap:8px;margin-bottom:10px"><button class="btn" data-act="socsec" data-rel="">← ${t('Zurück')}</button><b style="flex:1">${esc(soc.sec.title)}</b><input type="text" id="socq" placeholder="${t('Suchen …')}" value="${esc(soc.q)}"><button class="btn" data-act="soccsv">CSV</button></div>
        <div class="card">${!R ? '<div class="spin"></div>' : `<table class="tb"><tr><th>${t('Eintrag')}</th><th>${t('Details')}</th><th>${t('Datum')}</th></tr>${rows.slice(0, 1500).map((r) => `<tr><td>${esc(r.title || '')}</td><td class="muted">${r.texts.map(esc).join(' · ')}${(r.links || []).length ? ` <a href="#" data-act="soclink" data-u="${esc(r.links[0])}">↗</a>` : ''}</td><td class="muted" style="white-space:nowrap">${fmtD(r.date, true)}</td></tr>`).join('')}</table><p class="muted">${t('{0} Einträge', nf(R.total))}</p>`}</div>`;
    } else {
      const catName = (q) => q.replace(/_/g, ' ').replace(/^./, (m) => m.toUpperCase());
      body = Object.keys(cats).sort().map((q) => `<h3 class="s">${esc(catName(q))}</h3><div class="secgrid">${cats[q].sort((a, b) => b.n - a.n).map((s) => `<div class="secitem" data-act="socsec" data-rel="${esc(s.rel)}"><b>${esc(s.title)}</b><small>${nf(s.n)}</small></div>`).join('')}</div>`).join('');
    }
  }
  if (soc.tab !== 'overview' && !premium()) body = `<div class="lockbox"><div class="blurred">${body}</div><div class="cta"><div class="card" style="text-align:center"><h3 style="margin-top:0">🔓 ${t('Alle Listen, Chats und Daten mit Premium')}</h3><p class="muted">${t('Wer folgt dir nicht zurück, wer hat dir entfolgt, alle Nachrichten und jede Datenseite – mit Suche und CSV-Export.')}</p><button class="btn pri" data-act="view" data-v="shop">${t('Premium freischalten')}</button></div></div></div>`;
  el.innerHTML = h + body;
  $$('#social [data-count]').forEach((e) => countUp(e, +e.dataset.count));
  const q = $('#socq'); if (q) { q.oninput = () => { clearTimeout(q._t); q._t = setTimeout(() => { soc.q = q.value; renderSocial(); const n = $('#socq'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } }, 250); }; }
  const ml = $('#socmsgs'); if (ml) ml.scrollTop = ml.scrollHeight;
}
function socMsgs(x) {
  const ms = soc.thread.msgs; if (!ms) return '<div class="spin"></div>';
  const me = (m) => m.me || (x.me && m.from === x.me) || (x.owner && m.from === x.owner);
  const base = x.dir && x.dir !== '.' ? x.dir + '/' : '';
  return ms.slice(-3000).map((m) => `<div class="msg ${me(m) ? 'me' : ''}"><div class="b">${m.text ? esc(m.text).replace(/\n/g, '<br>') : ''}${(m.media || []).map((u) => /\.(jpe?g|png|webp|gif)$/i.test(u) && A.mode === 'native' && S.lib !== A.DEMO_ID ? `<img src="sc://media/${S.lib}/${(base + u).split('/').map(encodeURIComponent).join('/')}" loading="lazy">` : `<i>📎 ${esc(String(u).split('/').pop())}</i>`).join('')}</div><div class="t">${me(m) ? t('Ich') : esc(m.from)} · ${fmtD(m.t, true)}</div></div>`).join('');
}
async function socExport() {
  const x = soc.d.exports[soc.ei]; let rows, name;
  if (soc.tab === 'all' && soc.sec && soc.sec.data) { name = soc.sec.title; rows = [[t('Eintrag'), t('Details'), t('Datum')], ...soc.sec.data.rows.map((r) => [r.title, r.texts.join(' | '), r.date ? new Date(r.date).toISOString() : ''])]; }
  else { const P = socPeople(x); name = (BRAND[x.platform] || {}).name + ' ' + pl(soc.list); rows = [['Name', t('Seit')], ...(P[soc.list] || []).map((p) => [p.n, p.t ? new Date(p.t).toISOString().slice(0, 10) : ''])]; }
  const r = await A.socialCsv(name, rows); if (r && r.error === 'premium') return premiumNeeded('social'); if (r && r.ok) toast(t('Gespeichert'));
}

// ---------------- Shop ----------------
const FEATS = [
  ['👥', 'Social-Daten', 'Instagram, Facebook & Snapchat: wer folgt dir nicht zurück, wer hat entfolgt, alle Chats und Daten, CSV', 'Social data', 'Instagram, Facebook & Snapchat: who doesn’t follow back, who unfollowed, all chats and data, CSV', 'social'],
  ['🗂️', 'Mehrere Bibliotheken', 'Snapchat, Dropbox, Google Fotos … nebeneinander, mit einem Klick wechseln', 'Multiple libraries', 'Snapchat, Dropbox, Google Photos … side by side, switch with one click', 'libraries'],
  ['🎬', 'Jahresrückblick „Wrapped“', 'Animierte Story pro Jahr mit Top-Tag, Top-Monat und Orten', 'Year “Wrapped”', 'Animated story per year with top day, top month and places', 'wrapped'],
  ['🛠️', 'Datum reparieren', 'Aufnahmedatum aus Export oder Ordnername in die Fotos schreiben – mit Sicherung', 'Repair dates', 'Write the capture date from export or folder name into photos – with backup', 'repair'],
  ['📂', 'Sortiert kopieren', 'Alles nach Jahr und Monat in einen neuen Ordner kopieren', 'Copy sorted', 'Copy everything into year/month folders', 'sortcopy'],
  ['🧬', 'Duplikate finden', 'Gleiche Fotos in allen Ordnern aufspüren', 'Find duplicates', 'Track down identical photos across folders', 'duplicates'],
  ['📊', 'Alle Diagramme', 'Wärmebild, Wochentage, Tageszeit, Datumsquellen', 'All charts', 'Heat map, weekdays, time of day, date sources', 'statsCharts'],
  ['📱', 'Aufs Handy', 'Deine Chronik im WLAN auf dem Handy ansehen – mit QR-Code', 'To your phone', 'View your timeline on your phone over Wi-Fi – with QR code', 'phone'],
  ['🎨', '13 Premium-Designs + Neon Nacht', 'Mitternacht, Ozean, Aurora, Pastell, Mono, Kaffee … und eigene Akzentfarbe', '13 premium designs + Neon Night', 'Midnight, Ocean, Aurora, Pastel, Mono, Coffee … and your own accent color', 'accent'],
  ['⏱️', 'Diashow nach Wunsch', 'Tempo 3, 5 oder 8 Sekunden, Übergänge Schieben, Überblenden, Zoom', 'Custom slideshow', 'Speed 3, 5 or 8 seconds, slide, fade or zoom transitions', 'slideshowPro'],
  ['🖼️', 'Bilderrahmen-Modus', 'PC, Tablet oder zweiter Bildschirm als digitaler Bilderrahmen mit Uhr', 'Photo frame mode', 'Turn a PC, tablet or second screen into a digital photo frame with clock', 'frame'],
  ['🍂', 'Saison-Designs', 'Das Design wechselt automatisch mit der Jahreszeit', 'Seasonal designs', 'The design changes automatically with the season', 'seasonal'],
  ['🕰️', 'Damals & heute', 'Dieselbe Woche aus allen Jahren nebeneinander im Kalender', 'Then & now', 'The same week from every year side by side in the calendar', 'compare'],
];
const NEW_FEATS = ['social'];
async function renderShop() {
  const el = $('#shop'); const en = getLang() === 'en'; const st = S.store || {}; const owned = new Set(st.owned || []);
  const prod = (id) => (st.products || []).find((p) => p.id === id);
  const price = (id) => (prod(id) ? esc(prod(id).price) : '');
  const buyBtn = (id, label) => owned.has(id) ? `<button class="btn" disabled>✓ ${t('Gekauft')}</button>` : st.store ? `<button class="btn pri" data-act="buy" data-id="${id}" ${prod(id) ? '' : 'disabled'}>${label}</button>` : '';
  let h = `<div class="hero"><div class="sh"></div><span class="badge">${premium() ? '✓ ' + t('Aktiv') : 'PREMIUM'}</span><h2 style="margin-top:12px">Snap Chronik Premium</h2><p style="max-width:560px">${L(`Alle Ordner, Jahres-Storys, Datum reparieren, Duplikate, Handy-Ansicht und alle Designs. Die Grundfunktionen bleiben für immer kostenlos.`, `All your folders, year stories, date repair, duplicates, phone view and every design. The basics stay free forever.`)}</p></div>`;
  if (!st.store) h += `<div class="card" style="margin-top:16px">ℹ️ ${L(`Käufe gibt es in der Microsoft-Store-Version von Snap Chronik. Diese Setup-/Portable-Version enthält alle Gratis-Funktionen.`, `Purchases are available in the Microsoft Store version of Snap Chronik. This Setup/Portable version includes all free features.`)}${S.info.platform === 'win32' ? ` <a href="#" data-act="msstore">${L(`Microsoft Store öffnen`, `Open Microsoft Store`)}</a>` : ''}</div>`;
  if (st.error) h += `<div class="card" style="margin-top:12px;border-color:#e55">${esc(st.error)}</div>`;
  h += `<div class="plans">
    <div class="plan"><h4>${L(`Monatlich`, `Monthly`)}</h4><div class="muted">${L(`jederzeit kündbar`, `cancel anytime`)}</div><div class="price">${price('mc_premium_monat') || '—'}</div>${buyBtn('mc_premium_monat', L(`Abonnieren`, `Subscribe`))}</div>
    <div class="plan best"><span class="badge best-tag">${L(`Bester Preis`, `Best value`)}</span><h4>${L(`Jährlich`, `Yearly`)}</h4><div class="muted">${prod('mc_premium_jahr') && prod('mc_premium_jahr').trial ? (L(`7 Tage gratis testen`, `7 days free trial`)) : (L(`über 50 % sparen`, `save over 50 %`))}</div><div class="price">${price('mc_premium_jahr') || '—'}</div>${buyBtn('mc_premium_jahr', L(`Abonnieren`, `Subscribe`))}</div>
    <div class="plan"><h4>${L(`Für immer`, `Lifetime`)}</h4><div class="muted">${L(`einmal zahlen`, `pay once`)}</div><div class="price">${price('mc_lifetime') || '—'}</div>${buyBtn('mc_lifetime', L(`Kaufen`, `Buy`))}</div></div>
    <h3 class="s">${L(`Alles in Premium`, `Everything in Premium`)}</h3><div class="feat">${FEATS.map((f) => `<div class="f"><div class="ico">${f[0]}</div><div><b>${esc(L(f[1], f[3]))}${NEW_FEATS.includes(f[5]) ? ` <span class="badge">${t('NEU')}</span>` : ''}</b><small>${esc(L(f[2], f[4]))}</small></div></div>`).join('')}</div>
    <h3 class="s">${L(`Design-Pakete`, `Design packs`)}</h3><div class="plans">
    <div class="plan"><h4>📼 Retro Film</h4><div class="muted">Polaroid · Kodak Gold · Super 8 – ${L(`Körnung & Rahmen`, `grain & frames`)}</div><div class="price">${price('mc_pack_retro') || '—'}</div>${S.ent.packs.includes('retro') ? `<button class="btn" disabled>✓ ${t('Gekauft')}</button>` : buyBtn('mc_pack_retro', L(`Kaufen`, `Buy`))}</div>
    <div class="plan"><h4>🌃 Neon Nacht</h4><div class="muted">Cyber · Vaporwave · Club – ${L(`in Premium enthalten`, `included in Premium`)}</div><div class="price">${price('mc_pack_neon') || '—'}</div>${S.ent.packs.includes('neon') ? `<button class="btn" disabled>✓ ${t('Gekauft')}</button>` : buyBtn('mc_pack_neon', L(`Kaufen`, `Buy`))}</div>
    <div class="plan"><h4>🌲 ${L(`Natur`, `Nature`)} <span class="badge">${t('NEU')}</span></h4><div class="muted">${L(`Wald · Herbst · Bergsee`, `Forest · Autumn · Alpine Lake`)}</div><div class="price">${price('mc_pack_natur') || '—'}</div>${S.ent.packs.includes('natur') ? `<button class="btn" disabled>✓ ${t('Gekauft')}</button>` : buyBtn('mc_pack_natur', L(`Kaufen`, `Buy`))}</div>
    <div class="plan best"><span class="badge best-tag">${t('Spar-Paket')}</span><h4>🎁 ${L(`Alle Pakete`, `All packs`)}</h4><div class="muted">${L(`Retro + Neon + Natur, 9 Designs`, `Retro + Neon + Nature, 9 designs`)}</div><div class="price">${price('mc_pack_alle') || '—'}</div>${['retro', 'neon', 'natur'].every((x) => S.ent.packs.includes(x)) ? `<button class="btn" disabled>✓ ${t('Gekauft')}</button>` : buyBtn('mc_pack_alle', L(`Kaufen`, `Buy`))}</div></div>
    <h3 class="s">${L(`Designs – jedes 30 Sekunden ausprobieren`, `Designs – try any for 30 seconds`)}</h3><div class="skins" id="skingrid"></div>
    <h3 class="s">${L(`Gratis und Premium`, `Free vs. Premium`)}</h3><div class="card"><table class="tb cmp"><tr><th></th><th>${t('Gratis')}</th><th>Premium</th></tr>
    ${[[L(`Snapchat / Google Fotos / Ordner einlesen`, `Import Snapchat / Google Photos / folders`), 1, 1], [L(`Feed, Chronik, Rückblick, Karte, Alben`, `Feed, timeline, memories, map, albums`), 1, 1], [L(`Diashow, Favoriten, Sticker`, `Slideshow, favorites, stickers`), 1, 1], [L(`Datum-Prüfer (anzeigen)`, `Date checker (view)`), 1, 1], [L(`Bibliotheken`, `Libraries`), '1', '∞'], [L(`Kalender mit Wärmekarte`, `Calendar with heat map`), 1, 1], [L(`Tablet- & Hochformat-Layout, Touch-Modus`, `Tablet & portrait layout, touch mode`), 1, 1], ...FEATS.map((f) => [L(f[1], f[3]), 0, 1])].map(([l, a, b]) => `<tr><td>${esc(l)}</td><td>${a === 1 ? '✓' : a === 0 ? '–' : a}</td><td>${b === 1 ? '✓' : b}</td></tr>`).join('')}</table></div>
    <div class="row" style="margin-top:16px">${st.store ? `<button class="btn" data-act="restore">${t('Käufe wiederherstellen')}</button><button class="btn" data-act="managesubs">${L(`Abo verwalten`, `Manage subscription`)}</button>` : ''}</div>`;
  el.innerHTML = h; renderSkinGrid($('#skingrid'));
}
function renderSkinGrid(host) {
  host.innerHTML = S.skins.skins.map((s) => {
    const can = C.canUseSkin(s, S.ent); const on = (S.skin && S.skin.id === s.id);
    const tag = s.pack === 'free' ? t('Gratis') : can ? '✓' : s.pack === 'retro' ? 'Retro' : s.pack === 'neon' ? 'Neon' : s.pack === 'natur' ? 'Natur' : 'PRO';
    return `<div class="skin ${on ? 'on' : ''}" data-act="skin" data-id="${s.id}"><div class="pv" style="background:${s.bg}"><div class="n" style="background:${s.panel}"></div><div class="m">${[0, 1, 2, 3, 4, 5].map((i) => `<i style="background:${i === 1 ? s.acc : i === 4 ? s.acc2 : s.panel2}"></i>`).join('')}</div></div><div class="nm"><span>${esc(L(s.name, s.nameEn))}</span>${s.new ? `<span class="badge">${t('NEU')}</span>` : ''}<span class="badge ${can ? '' : 'ghost'}" style="${can ? '' : ''}">${tag}</span></div></div>`;
  }).join('');
}
function chooseSkin(id) {
  const s = S.skins.skins.find((x) => x.id === id); if (!s) return;
  if (C.canUseSkin(s, S.ent)) { stopPreview(); setSetting({ skin: id }).then(() => { applySkin(); renderView(); }); return; }
  // 30 Sekunden Live-Vorschau
  stopPreview(); S.preview = { id, until: Date.now() + (S.skins.previewSeconds || 30) * 1000 }; applySkin(); renderView();
  const bar = $('#previewbar'); bar.classList.add('on');
  const tick = () => { if (!S.preview) return; const left = Math.ceil((S.preview.until - Date.now()) / 1000); if (left <= 0) { stopPreview(); toast(L(`Vorschau beendet`, `Preview ended`)); return; } bar.innerHTML = `👀 ${esc(L(s.name, s.nameEn))} – ${L(`Vorschau`, `preview`)} ${left}s <button data-act="view" data-v="shop">${t('Premium freischalten')}</button><button data-act="stoppreview">✕</button>`; S.preview.t = setTimeout(tick, 1000); };
  tick();
}
function stopPreview() { if (!S.preview) return; clearTimeout(S.preview.t); S.preview = null; $('#previewbar').classList.remove('on'); applySkin(); if (S.view === 'shop' || S.view === 'settings') renderView(); }
function premiumNeeded(feature) {
  const en = getLang() === 'en'; const x = FEATS.find((f) => f[5] === feature) || FEATS[0];
  if (A.mode === 'web') return toast('Premium');
  const m = modal(`<div style="text-align:center"><div style="font-size:52px;animation:float 3s ease-in-out infinite">${x[0]}</div><h2>${esc(L(x[1], x[3]))}</h2><p class="muted">${esc(L(x[2], x[4]))}</p><div class="row" style="justify-content:center"><button class="btn" data-act="closemodal">${t('Schließen')}</button><button class="btn pri" id="toshop">${t('Premium freischalten')}</button></div></div>`);
  $('#toshop', m).onclick = () => { m.remove(); showView('shop'); };
}
async function buy(id) { const r = await A.storeBuy(id); S.store = r; S.ent = r.ent || C.entitlements(r.owned || []); if (r.msg) toast(r.msg); else if (r.owned && r.owned.includes(id)) { confetti(); toast(L(`Danke! Freigeschaltet.`, `Thank you! Unlocked.`)); } applySkin(); buildChrome(); renderView(); }

// ---------------- Einstellungen ----------------
function renderSettings() {
  const el = $('#settings'); const en = getLang() === 'en'; const s = S.settings;
  const sw = (k, on) => `<span class="switch ${on ? 'on' : ''}" data-act="sw" data-k="${k}"></span>`;
  el.innerHTML = `<h1 class="v">${t('Einstellungen')}</h1><p class="sub">Snap Chronik ${esc(S.info.version || '')}${S.info.portable ? ' · Portable' : ''}${S.info.store ? ' · Microsoft Store' : ''}</p>
  ${window.SCMoreApps ? SCMoreApps.banner() : ''}
  <div class="setcols"><div>
  <h3 class="s">${t('Design')}</h3><div class="skins" id="skingrid2"></div>
  <h3 class="s">${L(`Darstellung & Verhalten`, `Look & behaviour`)}</h3><div class="set">
    <label>${t('Sprache & Land')}</label><div><button class="btn" data-act="langpick">🌍 ${esc((SC_LANGS.find((x) => x[0] === getLang()) || [0, getLang()])[1])} · ${esc(countryName(getCountry()))}</button></div>
    <label>${t('Akzentfarbe')} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}</label><div class="row"><input type="color" id="accent" value="${esc(s.accent || (S.skin && S.skin.acc) || '#FFFC00')}" ${premium() ? '' : 'disabled'}><button class="btn" data-act="accentreset">${L(`Standard`, `Default`)}</button></div>
    <label>${t('Kachelgröße')}</label><div class="row">${[0, 1, 2, 3].map((i) => `<span class="chip ${(s.tile != null ? s.tile : 2) === i ? 'on' : ''}" data-act="tile" data-i="${i}">${['S', 'M', 'L', 'XL'][i]}</span>`).join('')}</div>
    <label>${t('Ecken')}</label><div class="row"><span class="chip ${!s.square ? 'on' : ''}" data-act="sq" data-v="0">${L(`Rund`, `Rounded`)}</span><span class="chip ${s.square ? 'on' : ''}" data-act="sq" data-v="1">${L(`Eckig`, `Square`)}</span></div>
    <label>${t('Sticker anzeigen')}</label><div>${sw('overlays', s.overlays !== false)}</div>
    <label>${t('Bewegung reduzieren')}</label><div>${sw('reduce', !!s.reduce)}</div>
    <label>${t('Ordner automatisch aktuell halten')}<small class="muted" style="display:block">${t('Neue, geänderte und gelöschte Dateien sofort zeigen – ohne neu einlesen')}</small></label><div>${sw('autoSync', s.autoSync !== false)}</div>
    <label>${t('Zeitleiste')}<small class="muted" style="display:block">${t('Tage als Überschriften')}</small></label><div>${sw('timeline', s.timeline !== false)}</div>
    <label>${t('Kompakt')}<small class="muted" style="display:block">${t('Kleine Kacheln')}</small></label><div>${sw('compact', !!s.compact)}</div>
    <label>${t('Saison-Design')} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}<small class="muted" style="display:block">${t('Wechselt mit der Jahreszeit')}</small></label><div>${sw('seasonal', !!s.seasonal)}</div>
    <label>${t('Touch-Modus')}<small class="muted" style="display:block">${t('Größere Knöpfe für Tablets')}</small></label><div class="row">${['auto', 'on', 'off'].map((k) => `<span class="chip ${(s.touch || 'auto') === k ? 'on' : ''}" data-act="touch" data-k="${k}">${t({ auto: 'Automatisch', on: 'An', off: 'Aus' }[k])}</span>`).join('')}</div>
  </div></div><div>
  <h3 class="s">${t('Diashow & Rahmen')}</h3><div class="set">
    <label>${L(`Diashow-Tempo`, `Slideshow speed`)} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}</label><div class="row">${[3000, 5000, 8000].map((ms) => `<span class="chip ${(s.slideMs || 5000) === ms ? 'on' : ''}" data-act="slidems" data-ms="${ms}">${ms / 1000}s</span>`).join('')}</div>
    <label>${t('Übergang')} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}</label><div class="row">${[['slide', 'Schieben'], ['fade', 'Überblenden'], ['zoom', 'Zoom']].map(([k, l]) => `<span class="chip ${(s.transition || 'slide') === k ? 'on' : ''}" data-act="trans" data-k="${k}">${t(l)}</span>`).join('')}</div>
    <label>${t('Bilderrahmen')} ${premium() ? '' : '<span class="badge ghost">PRO</span>'}</label><div class="row"><span class="chip ${s.frameFavs ? 'on' : ''}" data-act="sw" data-k="frameFavs">♥ ${t('Nur Favoriten')}</span><span class="chip ${s.frameClock !== false ? 'on' : ''}" data-act="sw" data-k="frameClock">🕐 ${t('Uhr anzeigen')}</span><button class="btn pri" data-act="frame">${svg('frame')} ${t('Bilderrahmen starten')}</button></div>
  </div>
  ${A.mode === 'native' ? `<h3 class="s">${L(`Bibliotheken`, `Libraries`)}</h3><div class="list">${S.libs.map((l) => `<div class="li" style="grid-template-columns:auto 1fr auto"><div style="font-size:22px;padding:0 6px">🗂️</div><div><b>${esc(l.name)}</b><small>${esc(l.root)}</small><small>${l.count != null ? t('{0} Elemente', nf(l.count)) : ''}${l.scannedAt ? ' · ' + esc(l.scannedAt.slice(0, 10)) : ''}</small></div><div class="row"><button class="btn" data-act="libchange" data-id="${l.id}" title="${t('Ordner wechseln')}">📁</button><button class="btn" data-act="libren" data-id="${l.id}" title="${t('Bibliothek umbenennen')}">✎</button><button class="btn" data-act="librescan" data-id="${l.id}">${svg('refresh')}</button><button class="btn" data-act="libdel" data-id="${l.id}">✕</button></div></div>`).join('')}</div><div class="row" style="margin-top:10px"><button class="btn" data-act="addlib">＋ ${t('Ordner hinzufügen')}</button></div>` : ''}
  ${S.info.testBuild ? `<h3 class="s">🧪 ${t('Test-Version')}</h3><div class="card testbox"><div class="row"><span class="chip ${S.settings.devPro ? 'on' : ''}" data-act="devpro">${S.settings.devPro ? '✓ ' : ''}${t('Pro zum Testen freischalten')}</span></div><p class="muted" style="font-size:12px;margin:8px 0 0">${t('Nur in der Test-Version zum Ausprobieren aller Pro-Funktionen und Designs. Die Store-Version enthält diesen Schalter nicht.')}</p></div>` : ''}
  ${A.mode === 'native' ? `<h3 class="s">🏆 ${t('Teilen & Belohnungen')}</h3><div class="set">
    <label>${t('Hinweis zum Teilen nach Erfolgen')}<small class="muted" style="display:block">${t('Höchstens einmal am Tag')}</small></label><div>${sw('shareHints', s.shareHints !== false)}</div>
    <label>${t('#Werbung beim Teilen anhängen')}</label><div>${sw('adTag', s.adTag !== false)}</div>
  </div><div class="row"><button class="btn" data-act="quest">🏆 ${t('Teilen & Belohnungen')}</button>${S.info.testBuild || S.info.dev ? `<button class="btn" data-act="simsuccess">🧪 ${t('Erfolgsmoment simulieren')}</button>` : ''}</div>` : ''}
  <h3 class="s">${L(`Hilfe`, `Help`)}</h3><div class="set"><label>${t('Tipps beim Benutzen anzeigen')}</label><div>${sw('tipsOn', s.tipsOn !== false)}</div></div><div class="row" style="flex-wrap:wrap"><button class="btn" data-act="guide">💡 ${t('Was kann Snap Chronik?')}</button><button class="btn" data-act="tipsreset">${t('Tipps wieder zeigen')}</button><button class="btn" data-act="storage">💾 ${t('Speicherplatz')}</button><button class="btn" data-act="welcome">${L(`Einführung zeigen`, `Show intro`)}</button><button class="btn" data-act="keys">${L(`Tastenkürzel`, `Keyboard shortcuts`)} (F1)</button></div>
  <h3 class="s">${t('Feedback & Ideen')}</h3><div class="row" style="flex-wrap:wrap"><button class="btn" data-act="feedback">💬 ${t('Feedback & Ideen')}</button><button class="btn" data-act="rate">⭐ ${t('App bewerten')}</button><button class="btn" data-act="shareapp">📤 ${t('App teilen')}</button><button class="btn" data-act="support">☕ ${t('Entwickler unterstützen')}</button><button class="btn" data-act="about">ℹ️ ${t('Über Snap Chronik')}</button></div>
  <p class="muted" style="font-size:12px">${t('Gefällt dir Snap Chronik? Eine ehrliche Bewertung im Store hilft mir sehr, damit mehr Leute die App finden.')}</p></div></div>
  <p class="muted" style="font-size:12px;margin-top:24px">${L(`Snap Chronik arbeitet offline. Deine Fotos verlassen nie deinen Computer, außer du teilst sie selbst. Nur der Reiter „Fertige Werbung“ lädt Werbegrafiken von flondy.github.io. Ortsnamen: GeoNames (CC BY 4.0). Online-Karte (optional): © OpenStreetMap-Mitwirkende.`, `Snap Chronik works offline. Your photos never leave your computer unless you share them yourself. Only the „Ready made ads“ tab loads promo graphics from flondy.github.io. Place names: GeoNames (CC BY 4.0). Online map (optional): © OpenStreetMap contributors.`)}<br>© 2019–2026 Flondy Dev. · flondy.dev@gmail.com</p>`;
  renderSkinGrid($('#skingrid2'));
  const ac = $('#accent'); if (ac) ac.oninput = async (e) => { await setSetting({ accent: e.target.value }); applySkin(); };
}
function showKeys() { modal(`<h2>${L(`Tastenkürzel`, `Keyboard shortcuts`)}</h2><table class="tb">${[['Strg+1 … 9', L(`Ansicht wechseln`, `Switch view`)], ['Strg+F', L(`Suchen`, `Search`)], ['← →', L(`Blättern`, `Previous / next`)], [L(`Leertaste`, `Space`), t('Diashow starten')], ['F', t('Favoriten')], ['S', 'Sticker'], ['I', t('Info')], [L(`Gedrückt halten / Rechtsklick`, `Hold / right-click`), L(`Auswahl starten`, `Start selection`)], [L(`Strg+Klick / Umschalt+Klick`, `Ctrl+click / Shift+click`), L(`Einzeln / Bereich auswählen`, `Select one / a range`)], ['Strg+A', L(`Alle auswählen`, `Select all`)], ['Esc', t('Schließen')], ['F1', L(`Diese Hilfe`, `This help`)]].map(([k, v]) => `<tr><td><code>${k}</code></td><td>${v}</td></tr>`).join('')}</table><div class="row" style="justify-content:flex-end;margin-top:12px"><button class="btn pri" data-act="closemodal">OK</button></div>`); }

// ---------------- Aufs Handy ----------------
async function phoneDialog() {
  if (!premium()) return premiumNeeded('phone');
  const r = await A.phoneStart(); if (r.error === 'premium') return premiumNeeded('phone'); if (r.error) return toast(r.error);
  const link = r.links[0] || ''; let qr = ''; try { const q = qrcode(0, 'M'); q.addData(link); q.make(); qr = q.createSvgTag(6, 0); } catch { /* */ }
  const en = getLang() === 'en';
  const m = modal(`<h2>📱 ${t('Aufs Handy')}</h2><p class="muted">${L(`Mit der Handy-Kamera scannen (gleiches WLAN wie dieser PC). Windows fragt eventuell einmal nach Netzwerkzugriff – „Zulassen“ wählen.`, `Scan with your phone camera (same Wi-Fi as this PC). Windows may ask once to allow network access – choose “Allow”.`)}</p><div style="text-align:center;margin:14px 0">${link ? `<div class="qr">${qr}</div><p><code>${esc(link)}</code></p>` : `<p>${L(`Keine WLAN-/LAN-Adresse gefunden.`, `No Wi-Fi/LAN address found.`)}</p>`}</div><p class="muted" style="font-size:12.5px">${L(`Im Link steckt ein Schlüssel – andere Geräte im Netz sehen ohne ihn nichts. Läuft, bis du stoppst oder Snap Chronik schließt.`, `The link contains a key, so other devices in your network see nothing. Stays active until you stop it or close Snap Chronik.`)}</p><div class="row" style="justify-content:flex-end"><button class="btn" id="pstop">${L(`Stoppen`, `Stop`)}</button><button class="btn pri" data-act="closemodal">OK</button></div>`);
  $('#pstop', m).onclick = async () => { await A.phoneStop(); m.remove(); toast(L(`Handy-Freigabe gestoppt`, `Phone sharing stopped`)); };
}


// ---------------- 1.3.0: Auswahl, eigene Alben, Sortierung, laufender Abgleich ----------------
const SORTS = [['new', 'Neueste zuerst'], ['old', 'Älteste zuerst'], ['name', 'Name (A–Z)'], ['size', 'Größte zuerst']];
const sortLabel = (k) => t((SORTS.find((x) => x[0] === k) || SORTS[0])[1]);
function popMenu(anchor, html) {
  $('.sortmenu') && $('.sortmenu').remove();
  const m = document.createElement('div'); m.className = 'menu sortmenu'; m.innerHTML = html; document.body.appendChild(m);
  const r = anchor.getBoundingClientRect(); const w = m.offsetWidth; m.style.left = Math.max(8, Math.min(innerWidth - w - 8, r.left)) + 'px'; m.style.top = (r.bottom + 6) + 'px';
  setTimeout(() => document.addEventListener('click', function close(e) { if (!m.contains(e.target)) { m.remove(); document.removeEventListener('click', close); } }), 0);
  return m;
}
function sortMenu(a) { popMenu(a, SORTS.map(([k, l]) => `<button data-act="sortpick" data-k="${k}" class="${S.sort === k ? 'on' : ''}">${S.sort === k ? '✓ ' : ''}${t(l)}</button>`).join('')); }
function chooseSort(k) { S.sort = k; setSetting({ sort: k }); buildChrome(); applyFilter(); if (S.view !== 'feed') showView('feed'); $('#v-feed').scrollTop = 0; }
function albumMenu(a, e) { if (e) e.stopPropagation(); popMenu(a, `<button data-act="ualren" data-id="${a.dataset.id}">✎ ${t('Umbenennen')}</button><button data-act="ualdel" data-id="${a.dataset.id}">✕ ${t('Löschen')}</button>`); }

// Auswahl
function toggleSel(m, list) {
  if (S.sel.has(m.id)) S.sel.delete(m.id); else S.sel.add(m.id);
  S.selAnchor = m.id; S.selList = list || S.list; S.selecting = S.sel.size > 0; syncSelUi();
}
function syncSelUi() {
  $$('#feed .tile, #favlist .tile').forEach((tl) => tl.classList.toggle('sel', S.sel.has(tl.dataset.i)));
  document.body.classList.toggle('selecting', S.selecting); renderSelBar();
  $$('#feed .daysel').forEach((b) => { b.textContent = dayLabel(b.dataset.day); });
}
function clearSel() { S.sel.clear(); S.selecting = false; S.selAnchor = null; syncSelUi(); }
function selItems() { return [...S.sel].map((id) => byId.get(id)).filter(Boolean); }
function selectAll(force) {
  const list = S.view === 'favs' ? (S.index ? S.index.items : []).filter((m) => m.fav) : S.list;
  if (!force && list.length && list.every((m) => S.sel.has(m.id))) { clearSel(); return; }
  for (const m of list) S.sel.add(m.id); S.selecting = S.sel.size > 0; S.selList = list; syncSelUi();
}
function renderSelBar() {
  let bar = $('#selbar'); if (!bar) { bar = document.createElement('div'); bar.id = 'selbar'; document.body.appendChild(bar); }
  if (!S.selecting) { bar.classList.remove('on'); bar.innerHTML = ''; return; }
  const n = S.sel.size; const l = selItems(); const allFav = l.length && l.every((m) => m.fav);
  const listAll = S.view === 'favs' ? (S.index ? S.index.items : []).filter((m) => m.fav) : S.list; const all = listAll.length && listAll.every((m) => S.sel.has(m.id));
  bar.innerHTML = `<button class="ib selx" data-act="selclose" title="Esc">✕</button><b>${t('{0} ausgewählt', nf(n))}</b><span class="sp"></span>
    <button class="btn" data-act="selall" title="Strg+A">${all ? t('Keine') : t('Alle')}</button>
    <button class="btn" data-act="selfav">${svg('heart')}<span>${allFav ? t('Kein Favorit') : t('Favorit')}</span></button>
    <button class="btn pri" data-act="selalbum">＋ <span>${t('Zum Album')}</span></button>
    ${S.filt.ualbum && S.view === 'feed' ? `<button class="btn" data-act="selremove">− <span>${t('Aus Album entfernen')}</span></button>` : ''}
    <button class="btn" data-act="selshow">${svg('play')}<span>${t('Diashow')}</span></button>
    ${A.mode === 'native' && S.lib !== A.DEMO_ID && window.SCPrivate ? `<button class="btn" data-act="selprivate">🔒 <span>${t('Privat')}</span></button>` : ''}
    ${window.SCTrash ? `<button class="btn" data-act="seltrash" title="Entf">🗑 <span>${t('Löschen')}</span></button>` : ''}
    ${A.mode === 'native' && S.lib !== A.DEMO_ID && n === 1 ? `<button class="btn" data-act="selfolder">${svg('folder')}<span>${t('Im Ordner zeigen')}</span></button>` : ''}`;
  bar.classList.add('on');
}
async function favSelected() {
  const l = selItems(); if (!l.length) return; const on = !l.every((m) => m.fav);
  for (const m of l) { m.fav = on; if (on) S.favs.add(m.id); else S.favs.delete(m.id); }
  await A.setFavs(S.lib, [...S.favs]);
  toast(on ? t('{0} zu Favoriten hinzugefügt', nf(l.length)) : t('{0} aus Favoriten entfernt', nf(l.length)));
  clearSel(); if (S.view === 'favs') renderFavs(); else { applyFilter(); }
}
// Eigene Alben
const saveAlbums = () => A.setAlbums(S.lib, S.albums);
function createAlbum(name, ids) {
  const a = { id: 'a' + Date.now().toString(36) + Math.floor(Math.random() * 1e4).toString(36), name: name.trim(), items: [...new Set(ids)], created: Date.now() };
  S.albums.unshift(a); saveAlbums(); if (S.view === 'albums') renderAlbums(); return a;
}
function addSelTo(a) {
  const before = a.items.length; const set = new Set(a.items); for (const id of S.sel) set.add(id); a.items = [...set]; saveAlbums();
  toast(t('{0} zu „{1}“ hinzugefügt', nf(a.items.length - before), a.name)); clearSel();
}
function albumPicker() {
  if (!S.sel.size) return;
  const m = modal(`<h2>${t('Zum Album hinzufügen')}</h2><p class="muted">${t('{0} ausgewählt', nf(S.sel.size))}</p>
    <div class="row" style="gap:8px"><input type="text" id="an" style="flex:1" placeholder="${t('Name des neuen Albums')}"><button class="btn pri" id="anew">${t('Neues Album')}</button></div>
    ${S.albums.length ? `<h3 class="s">${t('Meine Alben')}</h3><div class="list albpick">${S.albums.map((a) => `<button class="li" data-alb="${a.id}"><b>★ ${esc(a.name)}</b><small>${t('{0} Elemente', nf(a.items.length))}</small></button>`).join('')}</div>` : ''}
    <div class="row" style="justify-content:flex-end;margin-top:14px"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button></div>`);
  const inp = $('#an', m); setTimeout(() => inp.focus(), 30);
  const go = () => { const n = inp.value.trim(); if (!n) { inp.focus(); return; } const a = createAlbum(n, [...S.sel]); m.remove(); toast(t('Album „{0}“ mit {1} Elementen angelegt', a.name, nf(a.items.length))); clearSel(); if (window.SCQuestUI) setTimeout(() => SCQuestUI.successMoment(), 1200); };
  $('#anew', m).onclick = go; inp.onkeydown = (e) => { if (e.key === 'Enter') go(); };
  $$('[data-alb]', m).forEach((b) => (b.onclick = () => { const a = S.albums.find((x) => x.id === b.dataset.alb); m.remove(); if (a) addSelTo(a); }));
}
function removeSelFromAlbum() {
  const a = S.albums.find((x) => x.id === S.filt.ualbum); if (!a) return; const n0 = a.items.length;
  a.items = a.items.filter((id) => !S.sel.has(id)); saveAlbums(); toast(t('{0} aus „{1}“ entfernt', nf(n0 - a.items.length), a.name)); clearSel(); applyFilter();
}
function openUAlbum(id) { S.filt.album = null; S.filt.ualbum = id; buildChrome(); applyFilter(); showView('feed'); $('#v-feed').scrollTop = 0; }
function nameDialog(title, val, ok) {
  const m = modal(`<h2>${esc(title)}</h2><input type="text" id="nn" style="width:100%" value="${esc(val)}" placeholder="${t('Name')}"><div class="row" style="justify-content:flex-end;margin-top:14px"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="ok">OK</button></div>`);
  const inp = $('#nn', m); setTimeout(() => { inp.focus(); inp.select(); }, 30);
  const go = () => { const n = inp.value.trim(); if (!n) return inp.focus(); m.remove(); ok(n); }; $('#ok', m).onclick = go; inp.onkeydown = (e) => { if (e.key === 'Enter') go(); };
}
// Laufender Abgleich: der Hauptprozess meldet neue, geänderte und gelöschte Dateien
async function onLibChanged(p) {
  if (!p || p.id !== S.lib) return;
  const fv = $('#v-feed'); const top = fv ? fv.scrollTop : 0;
  const idx = await A.index(S.lib); if (!idx || !idx.items) return;
  S.index = idx; for (const it of S.index.items) { it.day = it.day || it.d.slice(0, 10); it.dt = new Date(it.d.replace(' ', 'T')); it.fav = S.favs.has(it.id); } splitHidden();
  for (const id of p.added || []) S.fresh.add(id);
  for (const id of p.removed || []) { S.sel.delete(id); S.fresh.delete(id); }
  S.selecting = S.sel.size > 0;
  S.libs = (await A.libs()) || S.libs;
  buildChrome(); applyFilter(); renderSelBar();
  if (fv && top) { while (fv.scrollHeight < top + fv.clientHeight && feedDone < S.days.length) { const s0 = $('#feed .more'); if (s0) s0.remove(); moreDays(30); } fv.scrollTop = top; }
  if (S.view !== 'feed') renderView();
  const a = (p.added || []).length, r = (p.removed || []).length, c = (p.changed || []).length;
  if (a || r || c) toast('⟳ ' + [a ? t('+{0} neu', nf(a)) : '', r ? t('−{0} entfernt', nf(r)) : '', c && !a && !r ? t('{0} geändert', nf(c)) : ''].filter(Boolean).join(' · '));
  prefetchThumbs(S.lib);
}

// ---------------- 1.3.0: Snap-Feed (wie TikTok: senkrecht blättern, Videos starten von selbst) ----------------
const reel = { on: false, list: [], src: [], i: 0, videosOnly: false, shuffle: false, vc: null, io: null };
function openReels(src, startId) {
  reel.src = (src || S.list).slice(); reel.videosOnly = !!S.settings.reelsVideosOnly; reel.on = true;
  buildReels(startId || (reel.src[0] && reel.src[0].id));
}
function reelList() { let l = reel.videosOnly ? reel.src.filter((m) => m.t === 'v') : reel.src.slice(); if (reel.shuffle) { for (let i = l.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [l[i], l[j]] = [l[j], l[i]]; } } return l; }
function buildReels(startId) {
  let el = $('#reels'); if (!el) { el = document.createElement('div'); el.id = 'reels'; document.body.appendChild(el); }
  reel.list = reelList(); if (reel.io) reel.io.disconnect();
  const en = getLang() === 'en';
  el.innerHTML = `<div class="rtop"><button class="ib" data-act="reelclose" title="Esc">✕</button><b>${t('Snap-Feed')}</b><span class="sp"></span><span class="rcount"></span></div><div class="rscroll"></div>
    <div class="rside"></div><div class="rinfo"></div>`;
  el.classList.add('on'); document.body.classList.add('reels-on');
  const sc = $('.rscroll', el);
  if (!reel.list.length) { sc.innerHTML = `<div class="rempty">🎬<p>${t(reel.videosOnly ? 'Keine Videos in dieser Auswahl.' : 'Nichts gefunden.')}</p></div>`; renderReelSide(); return; }
  const frag = document.createDocumentFragment();
  reel.list.forEach((m, i) => { const d = document.createElement('div'); d.className = 'rslide'; d.dataset.i = i; frag.appendChild(d); });
  sc.appendChild(frag);
  reel.io = new IntersectionObserver((es) => { for (const e of es) if (e.isIntersecting && e.intersectionRatio > 0.6) setReel(+e.target.dataset.i); }, { root: sc, threshold: [0.6] });
  $$('.rslide', sc).forEach((d) => reel.io.observe(d));
  const start = Math.max(0, reel.list.findIndex((m) => m.id === startId));
  reel.i = -1; sc.scrollTop = start * sc.clientHeight; setReel(start);
}
function fillSlide(d, m) {
  if (d._f) return; d._f = 1;
  if (m.t === 'v' && S.lib !== A.DEMO_ID) { const v = document.createElement('video'); v.src = A.media(S.lib, m); v.loop = true; v.playsInline = true; v.preload = 'metadata'; v.muted = !!S.settings.muted; v.volume = Math.min(1, Math.max(0, S.settings.volume ?? 1)); d.appendChild(v); d._vc = SCVideo.attach(v, videoOpts(d, m, { vertical: false, wheelVolume: false })); }
  else { const im = new Image(); im.src = A.media(S.lib, m); im.draggable = false; d.appendChild(im); }
  if (m.o && S.settings.overlays !== false) { const o = new Image(); o.className = 'ov'; o.src = A.overlay(S.lib, m); d.appendChild(o); }
}
function setReel(i) {
  if (i === reel.i || !reel.list[i]) return; reel.i = i; const sc = $('#reels .rscroll'); if (!sc) return;
  $$('.rslide', sc).forEach((d) => { const k = +d.dataset.i; if (Math.abs(k - i) <= 1) fillSlide(d, reel.list[k]); else if (d._f && Math.abs(k - i) > 3) { d.innerHTML = ''; d._f = 0; d._vc = null; } const v = d.querySelector('video'); if (v) { if (k === i) { v.muted = !!S.settings.muted; v.play().catch(() => {}); } else v.pause(); } });
  const cur = $(`.rslide[data-i="${i}"]`, sc); reel.vc = cur && cur._vc;
  renderReelSide();
}
function renderReelSide() {
  const el = $('#reels'); if (!el) return; const m = reel.list[reel.i]; const en = getLang() === 'en';
  $('.rcount', el).textContent = m ? `${nf(reel.i + 1)} / ${nf(reel.list.length)}  ↕` : '';
  const b = (act, ic, label, on) => `<button class="rbtn${on ? ' on' : ''}" data-act="${act}" title="${label}"><i>${ic}</i><span>${label}</span></button>`;
  $('.rside', el).innerHTML = (m ? b('reelfav', m.fav ? '♥' : '♡', t('Favorit'), m.fav) : '') + b('reelmute', S.settings.muted ? '🔇' : '🔊', t(S.settings.muted ? 'Ton an' : 'Ton aus')) + b('reelvid', '🎬', t('Nur Videos'), reel.videosOnly) + b('reelshuf', '🔀', t('Mischen'), reel.shuffle) + (m ? b('reelbig', '⤢', t('Großansicht')) : '');
  $('.rinfo', el).innerHTML = m ? `<b>${fmtDay(m.day)}</b><small>${fmtTime(m)}${m.album ? ' · ' + esc(m.album) : ''}</small>` : '';
}
function reelGo(d) { const sc = $('#reels .rscroll'); if (!sc || !reel.list.length) return; const i = Math.min(reel.list.length - 1, Math.max(0, reel.i + d)); sc.scrollTo({ top: i * sc.clientHeight, behavior: document.body.classList.contains('reduce') ? 'auto' : 'smooth' }); }
function closeReels() { const el = $('#reels'); if (el) { $$('video', el).forEach((v) => v.pause()); el.classList.remove('on'); el.innerHTML = ''; } if (reel.io) reel.io.disconnect(); reel.on = false; reel.vc = null; document.body.classList.remove('reels-on'); }
function reelKey(e) {
  const k = e.key;
  if (k === 'Escape') { closeReels(); return true; }
  if (k === 'ArrowDown' || k === 'PageDown') { reelGo(1); return true; }
  if (k === 'ArrowUp' || k === 'PageUp') { reelGo(-1); return true; }
  if (k === 'f' || k === 'F') { ACT.reelfav(); return true; }
  if (k === 'm' || k === 'M') { ACT.reelmute(); return true; }
  if (reel.vc) { if (k === 'ArrowLeft' || k === 'ArrowRight') { reel.vc.jump(k === 'ArrowLeft' ? -5 : 5); return true; } if (reel.vc.key(e)) return true; }
  return false;
}

// ---------------- 1.4.0: Sprache & Land ----------------
const countryName = (cc, lang) => { try { return new Intl.DisplayNames([lang || getLang()], { type: 'region' }).of(cc) || cc; } catch { return cc; } };
const flagOf = (cc) => (cc && cc.length === 2 ? String.fromCodePoint(...[...cc.toUpperCase()].map((c) => 0x1f1e6 + c.charCodeAt(0) - 65)) : '');
const FITS = { de: ['DE', 'AT', 'CH', 'LU', 'BE'], en: ['US', 'GB', 'IE', 'CA', 'AU'], es: ['ES', 'MX', 'AR', 'CO'], fr: ['FR', 'BE', 'CH', 'LU', 'CA'], it: ['IT', 'CH'], nl: ['NL', 'BE'], pl: ['PL'], pt: ['PT', 'BR'] };
const fitCountry = (lang, cc) => ((FITS[lang] || []).includes(cc) ? cc : SC_DEFAULT_COUNTRY[lang] || 'US');
function langPicker(first) {
  return new Promise((done) => {
    const start = [getLang(), getCountry()]; let lang = getLang(), cc = getCountry();
    const m = modal('<div id="lp"></div>', { noClose: true }); m.classList.add('langpick');
    const draw = () => {
      setLang(lang, cc);
      const list = [...new Set([cc, ...SC_COUNTRIES])].sort((a, b) => countryName(a, lang).localeCompare(countryName(b, lang), lang));
      $('#lp', m).innerHTML = `<div style="text-align:center;font-size:46px">🌍</div><h2 style="text-align:center;margin:4px 0">${t('Sprache & Land')}</h2>
        <p class="muted" style="text-align:center;margin-top:0">${t('Vorausgewählt nach deinem Gerät – später in den Einstellungen änderbar.')}</p>
        <div class="langs">${SC_LANGS.map(([c, n]) => `<button class="chip${c === lang ? ' on' : ''}" data-l="${c}">${n}</button>`).join('')}</div>
        <label class="muted" style="display:block;text-align:center;margin-top:16px">${t('Land')}</label>
        <div style="text-align:center;margin-top:6px"><select id="lpcc">${list.map((x) => `<option value="${x}" ${x === cc ? 'selected' : ''}>${flagOf(x)} ${esc(countryName(x, lang))}</option>`).join('')}</select></div>
        <p class="muted" style="text-align:center;font-size:12px">${t('Datum und Zahlen: {0}', esc(new Date().toLocaleDateString(getLocale(), { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })) + ' · ' + (1234567.89).toLocaleString(getLocale()))}</p>
        <div class="row" style="justify-content:center;margin-top:14px">${first ? '' : `<button class="btn" id="lpx">${t('Abbrechen')}</button>`}<button class="btn pri" id="lpok">${t('Weiter')}</button></div>`;
      $$('[data-l]', m).forEach((b) => (b.onclick = () => { const was = lang; lang = b.dataset.l; if (cc === start[1] || cc === SC_DEFAULT_COUNTRY[was] || cc === fitCountry(was, S.devCountry)) cc = fitCountry(lang, S.devCountry || start[1]); draw(); }));
      $('#lpcc', m).onchange = (e) => { cc = e.target.value; draw(); };
      $('#lpok', m).onclick = async () => { await setSetting({ lang, country: cc, langChosen: true }); m.remove(); buildChrome(); applyFilter(); renderView(); done(true); };
      const x = $('#lpx', m); if (x) x.onclick = () => { setLang(start[0], start[1]); m.remove(); buildChrome(); renderView(); done(false); };
    };
    draw();
  });
}

// ---------------- 1.4.0: Feedback, Bewertung, Unterstützen, Über ----------------
const FEEDBACK_MAIL = 'flondy.dev@gmail.com';
const FB_KINDS = ['Verbesserungsvorschlag', 'Fehler', 'Lob', 'Frage'];
const STORE_PAGE = 'https://play.google.com/store/apps/details?id=dev.flondy.snap';
const ABOUT_LINKS = [['Flondy.Dev', 'https://flondy.github.io/Flondy.Dev/'], ['Flondy Store', 'https://flondy.github.io/app-store/'], ['Google Play', 'https://play.google.com/store/apps/dev?id=6892475632884505831'], ['App Store', 'https://apps.apple.com/de/developer/marcel-single/id6823302676'], ['Linktree', 'https://linktr.ee/flondy'], ['Telegram', 'https://t.me/Flondy'], ['Instagram', 'https://www.instagram.com/flondy.dev'], ['TikTok', 'https://www.tiktok.com/@flondy.dev'], ['YouTube', 'https://www.youtube.com/@Flondy-dev'], ['Impressum', 'https://flondy.github.io/app-store/impressum.html'], ['Nutzungsbedingungen', 'https://marcel-2025.github.io/nutzungsbedingungen.html'], ['Datenschutz', 'https://marcel-2025.github.io/datenschutz.html']];
// nur Windows/Desktop und Web (in Android-/iOS-Apps nicht erlaubt)
const SUPPORT_LINKS = [['Patreon', 'https://www.patreon.com/cw/Flondy'], ['Spenden (PayPal)', 'https://www.paypal.com/paypalme/MSingle72'], ['Downloads', 'https://flondydev.wixsite.com/flondy/downloads']];
function feedbackMail(kind, text, reply, device) {
  let body = text.trim(); if (reply && reply.trim()) body += '\n\n— Antwort an: ' + reply.trim(); if (device) body += '\n\n— ' + device;
  return { subject: `[Snap Chronik ${S.info.version || ''}] ${kind}`, body };
}
function feedbackDialog() {
  let kind = FB_KINDS[0];
  const m = modal(`<h2>💬 ${t('Feedback & Ideen')}</h2><p class="muted">${t('Verbesserungsvorschläge, Fehler oder Fragen? Schreib mir – die Nachricht geht per E-Mail an {0}.', FEEDBACK_MAIL)}</p>
    <div class="row fbk">${FB_KINDS.map((k, i) => `<span class="chip${i ? '' : ' on'}" data-k="${k}">${t(k)}</span>`).join('')}</div>
    <textarea id="fbt" rows="6" style="width:100%;margin-top:10px" placeholder="${esc(t('Deine Nachricht'))}"></textarea>
    <input type="text" id="fbm" style="width:100%;margin-top:8px" placeholder="${esc(t('E-Mail für eine Antwort (optional)'))}">
    <label class="row" style="margin-top:8px;gap:8px;cursor:pointer"><input type="checkbox" id="fbd" checked> <span>${t('Geräte-Infos anhängen (App-Version, Windows-Version, Gerät – keine persönlichen Daten)')}</span></label>
    <div class="row" style="justify-content:flex-end;margin-top:12px"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="fbs">${t('Senden')}</button></div>`);
  m.classList.add('feedback');
  $$('.fbk .chip', m).forEach((c) => (c.onclick = () => { kind = c.dataset.k; $$('.fbk .chip', m).forEach((x) => x.classList.toggle('on', x === c)); }));
  $('#fbs', m).onclick = () => {
    const text = $('#fbt', m).value; if (!text.trim()) { $('#fbt', m).focus(); return; }
    const dev = $('#fbd', m).checked ? `Snap Chronik ${S.info.version} · Windows ${S.info.os || ''} ${S.info.arch || ''}${S.info.store ? ' · Microsoft Store' : S.info.portable ? ' · Portable' : ''}` : null;
    const r = feedbackMail(t(kind), text, $('#fbm', m).value, dev);
    A.openLink(`mailto:${FEEDBACK_MAIL}?subject=${encodeURIComponent(r.subject)}&body=${encodeURIComponent(r.body)}`); m.remove(); toast('✉️ ' + t('E-Mail-Programm geöffnet'));
  };
  setTimeout(() => $('#fbt', m).focus(), 30);
}
function aboutDialog() {
  const links = ABOUT_LINKS.concat(SUPPORT_LINKS);
  modal(`<h2>Snap Chronik ${esc(S.info.version || '')}</h2><p class="muted">${t('Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto.')}</p>
    ${window.SCMoreApps ? SCMoreApps.banner() : ''}
    <div class="row" style="flex-wrap:wrap;gap:6px">${links.map(([n, u]) => `<span class="chip" data-act="extlink" data-u="${esc(u)}">${esc(t(n))}</span>`).join('')}</div>
    <p class="muted" style="font-size:12px;margin-top:14px">© 2019–2026 Flondy Dev. · <a href="#" data-act="feedback">${FEEDBACK_MAIL}</a></p>
    <div class="row" style="justify-content:flex-end"><button class="btn pri" data-act="closemodal">${t('Schließen')}</button></div>`);
}
async function supportDialog() {
  // 1.5.0: Store-Version: die drei Danke-Geschenke als Microsoft-Store-Add-ons; Setup/Portable: PayPal und Patreon
  const tips = window.SCQuestUI ? await SCQuestUI.tipsHtml() : '';
  const m = modal(`<h2>☕ ${t('Entwickler unterstützen')}</h2><p class="muted">${t('Snap Chronik wird von einer Person entwickelt. Wenn dir die App gefällt, kannst du mir einen Kaffee ausgeben – es wird nichts freigeschaltet, es ist einfach ein Danke.')}</p>
    ${tips || `<div class="row" style="flex-wrap:wrap">${SUPPORT_LINKS.slice(0, 2).map(([n, u]) => `<button class="btn pri" data-act="extlink" data-u="${esc(u)}">${esc(t(n))}</button>`).join('')}</div>`}
    <div class="row" style="justify-content:flex-end;margin-top:12px"><button class="btn" data-act="closemodal">${t('Schließen')}</button></div>`);
  m.addEventListener('click', (e) => { const b = e.target.closest('[data-tip]'); if (b) { m.remove(); SCQuestUI.buyTip(b.dataset.tip); } });
}
// ---------------- Hilfsdialoge & Effekte ----------------
function modal(html, opts = {}) {
  const m = document.createElement('div'); m.className = 'modal'; m.innerHTML = `<div class="box">${html}</div>`;
  if (!opts.noClose) m.addEventListener('click', (e) => { if (e.target === m) m.remove(); });
  document.body.appendChild(m); return m;
}
function confetti() {
  if (document.body.classList.contains('reduce')) return;
  const cv = $('#confetti'); cv.width = innerWidth; cv.height = innerHeight; const g = cv.getContext('2d');
  const css = getComputedStyle(document.documentElement); const cols = [css.getPropertyValue('--acc'), css.getPropertyValue('--acc2'), '#ff4d6d', '#ffffff', '#7CFFB2'];
  const P = Array.from({ length: 160 }, () => ({ x: innerWidth / 2 + (Math.random() - 0.5) * 200, y: innerHeight / 3, vx: (Math.random() - 0.5) * 14, vy: -Math.random() * 14 - 4, r: Math.random() * 6 + 3, c: cols[Math.floor(Math.random() * cols.length)], a: Math.random() * 6, va: (Math.random() - 0.5) * 0.3 }));
  let f = 0; const step = () => { g.clearRect(0, 0, cv.width, cv.height); for (const p of P) { p.vy += 0.38; p.x += p.vx; p.y += p.vy; p.a += p.va; g.save(); g.translate(p.x, p.y); g.rotate(p.a); g.fillStyle = p.c; g.fillRect(-p.r / 2, -p.r / 4, p.r, p.r / 2); g.restore(); } if (++f < 140) requestAnimationFrame(step); else g.clearRect(0, 0, cv.width, cv.height); };
  step();
}

// ---------------- Aktionen ----------------
const ACT = {
  view: (a) => showView(a.dataset.v), chip: (a) => { const f = a.dataset.f; if (S.filt.types.has(f)) S.filt.types.delete(f); else { if (f === 'p') S.filt.types.delete('v'); if (f === 'v') S.filt.types.delete('p'); S.filt.types.add(f); } buildChrome(); applyFilter(); showView('feed'); },
  jump: (a) => jumpTo(a.dataset.p), clearalbum: () => { S.filt.album = null; S.filt.ualbum = null; buildChrome(); applyFilter(); },
  clearfolder: () => { S.filt.folder = null; buildChrome(); applyFilter(); renderFtree(); },
  ftree: () => { S.ftree = !S.ftree; if (S.view !== 'feed') showView('feed'); buildChrome(); renderFtree(); },
  ftclose: () => { S.ftree = false; buildChrome(); renderFtree(); },
  ftopen: (a, e) => { e.stopPropagation(); const p = a.dataset.p; if (S.fopen.has(p)) S.fopen.delete(p); else S.fopen.add(p); renderFtree(); },
  ftpick: (a) => { S.filt.folder = a.dataset.p || null; if (S.filt.folder) S.fopen.add(S.filt.folder); buildChrome(); applyFilter(); $('#v-feed').scrollTop = 0; renderFtree(); prefetchThumbs(S.lib); },
  fthide: (a, e) => { e.stopPropagation(); toggleHidden(a.dataset.p); },
  ftshowall: () => { S.hidden = []; saveHidden(); },
  hidefolder: (a) => { const p = a.dataset.p; if (!p) return; closeLb(); if (!S.hidden.includes(p)) toggleHidden(p); toast('🙈 ' + t('Ordner ausgeblendet') + ': ' + p); },
  daysel: (a, e) => { e.stopPropagation(); toggleDay(a.dataset.day); },
  orient: async (a) => { S.filt.orient = S.filt.orient === a.dataset.o ? null : a.dataset.o; if (S.filt.orient && A.ratios) { try { Object.assign(S.ratio || (S.ratio = {}), (await A.ratios(S.lib)) || {}); } catch { /* geschätzt */ } } buildChrome(); applyFilter(); showView('feed'); },
  srcchip: (a) => { S.filt.src = S.filt.src === a.dataset.k ? null : a.dataset.k; buildChrome(); applyFilter(); showView('feed'); },
  sortmenu: (a, e) => sortMenu(a, e), sortpick: async (a) => { $('.sortmenu') && $('.sortmenu').remove(); chooseSort(a.dataset.k); },
  resetfilter: () => { S.filt.types.clear(); S.filt.orient = null; S.filt.src = null; S.filt.folder = null; S.filt.album = null; S.filt.ualbum = null; S.filt.q = ''; $('#q').value = ''; S.sort = 'new'; setSetting({ sort: 'new' }); buildChrome(); applyFilter(); showView('feed'); },
  reels: () => openReels(S.list), favreels: () => openReels((S.index ? S.index.items : []).filter((m) => m.fav)), reelclose: () => closeReels(), reelgo: (a) => reelGo(+a.dataset.d),
  reelfav: async () => { const m = reel.list[reel.i]; if (!m) return; m.fav = !m.fav; if (m.fav) S.favs.add(m.id); else S.favs.delete(m.id); await A.setFavs(S.lib, [...S.favs]); renderReelSide(); const tl = $(`#feed .tile[data-i="${m.id}"]`); if (tl) { const f = $('.fav', tl); if (m.fav && !f) tl.insertAdjacentHTML('afterbegin', '<span class="fav">♥</span>'); else if (!m.fav && f) f.remove(); } },
  reelmute: async () => { S.settings.muted = !S.settings.muted; $$('#reels video').forEach((v) => (v.muted = !!S.settings.muted)); await setSetting({ muted: S.settings.muted }); renderReelSide(); },
  reelvid: async () => { reel.videosOnly = !reel.videosOnly; await setSetting({ reelsVideosOnly: reel.videosOnly }); const cur = reel.list[reel.i]; buildReels(cur && cur.id); },
  reelshuf: () => { reel.shuffle = !reel.shuffle; const cur = reel.list[reel.i]; buildReels(cur && cur.id); },
  reelbig: () => { const m = reel.list[reel.i]; closeReels(); if (m) openLb(S.list.includes(m) ? S.list : reel.src, m); },
  selclose: () => clearSel(), selall: () => selectAll(), selfav: () => favSelected(), selalbum: () => albumPicker(), selremove: () => removeSelFromAlbum(),
  selshow: () => { const l = selItems(); if (l.length) { clearSel(); openLb(l, l[0], true); } }, selfolder: () => { const l = selItems(); if (l[0]) A.showFile(S.lib, l[0].rel); },
  ualbum: (a) => openUAlbum(a.dataset.id), ualnew: () => nameDialog(t('Neues Album'), '', (n) => createAlbum(n, [])),
  ualmenu: (a, e) => albumMenu(a, e), ualren: (a) => { $('.sortmenu') && $('.sortmenu').remove(); const al = S.albums.find((x) => x.id === a.dataset.id); if (al) nameDialog(t('Album umbenennen'), al.name, (n) => { al.name = n; saveAlbums(); renderAlbums(); }); },
  ualdel: (a) => { $('.sortmenu') && $('.sortmenu').remove(); const al = S.albums.find((x) => x.id === a.dataset.id); if (!al) return; const m = modal(`<h2>${esc(al.name)}</h2><p>${t('Album löschen? Die Bilder bleiben in deinem Ordner, nur die Zusammenstellung wird entfernt.')}</p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="del">${t('Löschen')}</button></div>`); $('#del', m).onclick = () => { S.albums = S.albums.filter((x) => x.id !== al.id); if (S.filt.ualbum === al.id) S.filt.ualbum = null; saveAlbums(); m.remove(); renderAlbums(); }; },
  lib: async (a) => { $('.libsel .menu') && $('.libsel .menu').remove(); await openLib(a.dataset.id); }, addlib: () => addLibrary(), demo: async () => { $('.modal') && $('.modal').remove(); $('.libsel .menu') && $('.libsel .menu').remove(); await openLib(A.DEMO_ID); },
  libchange: async (a) => { $('.libsel .menu') && $('.libsel .menu').remove(); const id = a.dataset.id || S.lib; if (!id) return; const changed = await A.changeLib(id); if (!changed) return; S.libs = await A.libs(); await openLib(id); await scanLib(id); },
  libremove: async (a) => { const id = a.dataset.id || S.lib; const l = S.libs.find((x) => x.id === id); if (!l) return; const m = modal(`<h2>${esc(l.name)}</h2><p>${L(`Bibliothek aus Snap Chronik entfernen? Deine Fotos bleiben unberührt, nur Index und Vorschaubilder werden entfernt.`, `Remove this library from Snap Chronik? Your photos stay untouched, only the index and thumbnails are removed.`)}</p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="del">${L(`Entfernen`, `Remove`)}</button></div>`); $('#del', m).onclick = async () => { S.libs = await A.removeLib(l.id); m.remove(); if (S.lib === l.id) { if (S.libs[0]) openLib(S.libs[0].id); else { S.index = null; S.lib = null; renderEmpty(); } } else renderSettings(); }; },
  rescan: () => S.lib && S.lib !== A.DEMO_ID && scanLib(S.lib), stopjob: () => A.stop && A.stop(),
  slideshow: () => S.list.length && openLb(S.list, S.list[0], true), random: () => { const it = S.index && S.index.items; if (it && it.length) openLb(it, it[Math.floor(Math.random() * it.length)]); },
  phone: () => phoneDialog(),
  lbclose: () => closeLb(), fav: () => toggleFav(lb.list[lb.i]), play: () => togglePlay(), lbinfo: () => { $('#lb').classList.toggle('info'); renderAside(lb.list[lb.i]); },
  ovtoggle: async () => { await setSetting({ overlays: S.settings.overlays === false }); showLb(); },
  showfile: () => A.showFile(S.lib, lb.list[lb.i].rel), openfile: () => A.openFile(S.lib, lb.list[lb.i].rel), showfile2: (a) => A.showFile(S.lib, byId.get(a.dataset.id).rel),
  wrapped: (a) => wrapped(a.dataset.y), checktab: (a) => { checkTab = a.dataset.k; renderCheck(); }, repair: () => doRepair(), sortcopy: () => doSortCopy(), dupes: () => doDupes(),
  socexp: (a) => { soc.ei = +a.dataset.i; soc.sec = null; soc.thread = null; soc.cmp = null; soc.list = null; soc.q = ''; renderSocial(); }, soctab: (a) => { soc.tab = a.dataset.k; soc.q = ''; renderSocial(); },
  soclist: (a) => { soc.tab = 'people'; soc.list = a.dataset.k; soc.q = ''; renderSocial(); }, soclink: (a) => A.openLink(a.dataset.u), soccsv: () => socExport(),
  socsec: async (a) => { soc.q = ''; const rel = a.dataset.rel; if (!rel) { soc.sec = null; return renderSocial(); } const x = soc.d.exports[soc.ei]; const s0 = x.sections.find((y) => y.rel === rel); soc.sec = { rel, title: s0 ? s0.title : rel, data: null }; renderSocial(); if (!premium()) return; const r = await A.socialSection(S.lib, soc.ei, rel); if (r && r.error === 'premium') return premiumNeeded('social'); if (soc.sec && soc.sec.rel === rel) { soc.sec.data = r && !r.error ? r : { total: 0, rows: [] }; renderSocial(); } },
  socthread: async (a) => { const id = a.dataset.id; soc.thread = { id, msgs: null }; renderSocial(); if (!premium()) return; const r = await A.socialThread(S.lib, soc.ei, id); if (soc.thread && soc.thread.id === id) { soc.thread.msgs = Array.isArray(r) ? r : []; renderSocial(); } },
  socrefresh: () => renderSocial(true),
  chat: (a) => showChat(a.dataset.u), skin: (a) => chooseSkin(a.dataset.id), stoppreview: () => stopPreview(), buy: (a) => buy(a.dataset.id),
  restore: async () => { await refreshStore(); toast(L(`Käufe wiederhergestellt`, `Purchases restored`)); }, managesubs: () => A.openLink('ms-windows-store://downloadsandupdates'), msstore: () => A.openLink('ms-windows-store://search/?query=Snap%20Chronik'),
  myloc: () => myLocation(), pinclose: () => { map.sel = null; $('#mappin')?.remove(); drawMap(); }, pinopen: () => { const el = $('#mappin'); if (el) openLb(el._items, el._items[0]); },
  pinzoom: () => { const el = $('#mappin'); if (!el) return; const it = el._items; const la = it.reduce((s, m) => s + m.lat, 0) / it.length, lo = it.reduce((s, m) => s + m.lon, 0) / it.length; map.z = Math.min(18, map.z + 2); [map.cx, map.cy] = t2(la, lo, map.z); drawMap(); },
  maponline: () => { map.online = !map.online; renderMap(); }, mapz: (a) => mapZoom(+a.dataset.d), mapreset: () => mapReset(),
  sw: async (a) => { const k = a.dataset.k; if (k === 'seasonal' && !premium() && !S.settings.seasonal) return premiumNeeded('seasonal'); const cur = ['overlays', 'frameClock', 'autoSync', 'timeline', 'shareHints', 'adTag', 'tipsOn'].includes(k) ? S.settings[k] !== false : !!S.settings[k]; await setSetting({ [k]: !cur }); if (k === 'autoSync') A.watchLib(!cur ? S.lib : null); applyLook(); if (k === 'seasonal') applySkin(); renderSettings(); if (k === 'overlays' || k === 'timeline' || k === 'compact') { buildChrome(); applyFilter(); } },
  trans: async (a) => { if (a.dataset.k !== 'slide' && !premium()) return premiumNeeded('slideshowPro'); await setSetting({ transition: a.dataset.k }); renderSettings(); },
  touch: async (a) => { await setSetting({ touch: a.dataset.k }); applyLook(); renderSettings(); },
  mute: async () => { S.settings.muted = !S.settings.muted; applyVolume(); await setSetting({ muted: S.settings.muted }); showLbTopOnly(); },
  favshow: () => { const l = (S.index ? S.index.items : []).filter((m) => m.fav); if (l.length) openLb(l, l[0], true); },
  favframe: async () => { if (!premium()) return premiumNeeded('frame'); await setSetting({ frameFavs: true }); startFrame(); },
  frame: () => startFrame(), pro: (a) => premiumNeeded(a.dataset.f), calnav: (a) => calGo(+a.dataset.d), calym: (a) => { const [y, m] = a.dataset.ym.split('-').map(Number); cal.dir = y * 12 + m > cal.ym[0] * 12 + cal.ym[1] ? 1 : -1; cal.ym = [y, m]; cal.day = null; renderCal(); },
  calday: (a) => { cal.day = a.dataset.d; $$('#cal .cd.sel').forEach((e) => e.classList.remove('sel')); a.classList.add('sel'); renderCalDay(); },
  caltoday: () => { const n = new Date(); cal.dir = 1; cal.ym = [n.getFullYear(), n.getMonth() + 1]; cal.day = todayStr(); renderCal(); },
  lbcal: (a) => { closeLb(); calJump(a.dataset.d); },
  tile: async (a) => { await setSetting({ tile: +a.dataset.i }); applyLook(); renderSettings(); }, sq: async (a) => { await setSetting({ square: a.dataset.v === '1' }); applyLook(); renderSettings(); },
  slidems: async (a) => { if (!premium()) return premiumNeeded('slideshowPro'); await setSetting({ slideMs: +a.dataset.ms }); renderSettings(); }, accentreset: async () => { await setSetting({ accent: null }); applySkin(); renderSettings(); },
  libren: (a) => { const l = S.libs.find((x) => x.id === a.dataset.id); const m = modal(`<h2>${L(`Bibliothek umbenennen`, `Rename library`)}</h2><input type="text" id="nn" style="width:100%" value="${esc(l.name)}"><div class="row" style="justify-content:flex-end;margin-top:14px"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="ok">OK</button></div>`); const inp = $('#nn', m); inp.focus(); inp.select(); const go = async () => { const n = inp.value.trim(); if (n) { S.libs = await A.renameLib(l.id, n); updStats(); renderSettings(); } m.remove(); }; $('#ok', m).onclick = go; inp.onkeydown = (e) => { if (e.key === 'Enter') go(); }; },
  librescan: (a) => scanLib(a.dataset.id), libdel: async (a) => { const l = S.libs.find((x) => x.id === a.dataset.id); const m = modal(`<h2>${esc(l.name)}</h2><p>${L(`Bibliothek aus Snap Chronik entfernen? Deine Fotos bleiben unberührt, nur Index und Vorschaubilder werden entfernt.`, `Remove this library from Snap Chronik? Your photos stay untouched, only the index and thumbnails are removed.`)}</p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="del">${L(`Entfernen`, `Remove`)}</button></div>`); $('#del', m).onclick = async () => { S.libs = await A.removeLib(l.id); m.remove(); if (S.lib === l.id) { if (S.libs[0]) openLib(S.libs[0].id); else { S.index = null; S.lib = null; renderEmpty(); } } else renderSettings(); }; },
  devpro: async () => { if (!S.info.testBuild) return; await setSetting({ devPro: !S.settings.devPro }); S.info = await A.info(); await refreshStore(true); applySkin(); buildChrome(); renderSettings(); toast(S.settings.devPro ? '🧪 ' + t('Pro zum Testen aktiv') : t('Pro-Test aus')); },
  welcome: () => showWelcome(), langpick: () => langPicker(false),
  quest: () => window.SCQuestUI && SCQuestUI.open(), guide: () => window.SCGuideUI && SCGuideUI.open(), storage: () => window.SCGuideUI && SCGuideUI.storage(), tipsreset: () => window.SCGuideUI && SCGuideUI.resetTips(), simsuccess: async () => { const q = SCQuest.norm(S.settings.quest); q.hintDay = -1; q.hintPause = 0; await setSetting({ quest: q }); SCQuestUI.successMoment(true); },
  feedback: () => { $$('.modal').forEach((x) => x.remove()); feedbackDialog(); }, about: () => aboutDialog(), support: () => supportDialog(), extlink: (a) => A.openLink(a.dataset.u),
  rate: () => A.openLink(S.info.store ? 'ms-windows-store://search/?query=Snap%20Chronik' : STORE_PAGE),
  shareapp: () => window.SCShare.openShare(), keys: () => showKeys(), closemodal: (a) => a.closest('.modal').remove(),
};
document.addEventListener('click', (e) => {
  const a = e.target.closest('[data-act]'); if (a && ACT[a.dataset.act]) { e.preventDefault(); ACT[a.dataset.act](a, e); return; }
  const tl = e.target.closest('.tile'); if (tl && !e.target.closest('.li .btn')) {
    if (press.fired) { press.fired = false; return; }
    const m = byId.get(tl.dataset.i); if (!m) return; const list = tl._list && tl._list.includes(m) ? tl._list : S.list;
    if (selectable(tl) && (e.shiftKey && S.selAnchor)) { for (const id of C.rangeIds(list, S.selAnchor, m.id)) S.sel.add(id); S.selecting = true; S.selList = list; syncSelUi(); return; }
    if (selectable(tl) && (S.selecting || e.ctrlKey || e.metaKey)) { toggleSel(m, list); return; }
    openLb(list, m);
  }
});
// 1.3.0: Gedrückt halten (Maus oder Touch) oder Rechtsklick auf ein Bild öffnet die Auswahl
const press = { timer: null, fired: false, x: 0, y: 0 };
const selectable = (tl) => !!tl.closest('#feed, #favlist');
document.addEventListener('pointerdown', (e) => {
  const tl = e.target.closest('.tile'); if (!tl || !selectable(tl) || e.button > 0) return; press.fired = false; press.x = e.clientX; press.y = e.clientY;
  clearTimeout(press.timer); press.timer = setTimeout(() => {
    const m = byId.get(tl.dataset.i); if (!m) return; press.fired = true; press.timer = null;
    // 1.4.0: nach dem Gedrückthalten weiterziehen markiert alles dazwischen (wie in einer Galerie)
    const list = tl._list || S.list; const add = !S.sel.has(m.id) || !S.selecting;
    press.drag = { anchor: m.id, base: new Set(S.sel), add, list, last: null, y: press.y };
    dragSelTo(m.id);
    if (navigator.vibrate) try { navigator.vibrate(20); } catch { /* */ }
  }, 480);
});
function dragSelTo(id) {
  const d = press.drag; if (!d || id === d.last) return; d.last = id;
  const range = C.rangeIds(d.list, d.anchor, id); const next = new Set(d.base);
  for (const x of range) { if (d.add) next.add(x); else next.delete(x); }
  S.sel = next; S.selAnchor = d.anchor; S.selList = d.list; S.selecting = S.sel.size > 0; syncSelUi();
}
function dragSelAt(x, y) { const el = document.elementFromPoint(x, y); const tl = el && el.closest && el.closest('.tile'); if (tl && selectable(tl)) dragSelTo(tl.dataset.i); }
function dragScroller() { return S.view === 'favs' ? $('#v-favs') : $('#v-feed'); }
document.addEventListener('pointermove', (e) => {
  if (press.timer && Math.hypot(e.clientX - press.x, e.clientY - press.y) > 10) { clearTimeout(press.timer); press.timer = null; }
  const d = press.drag; if (!d) return;
  d.x = e.clientX; d.y = e.clientY; dragSelAt(e.clientX, e.clientY);
  // am oberen/unteren Rand mitscrollen
  const sc = dragScroller(); if (!sc) return; const r = sc.getBoundingClientRect(); const edge = 70;
  d.speed = e.clientY < r.top + edge ? -Math.ceil((r.top + edge - e.clientY) / 4) : e.clientY > r.bottom - edge ? Math.ceil((e.clientY - (r.bottom - edge)) / 4) : 0;
  if (d.speed && !d.tick) d.tick = setInterval(() => { const dd = press.drag; if (!dd || !dd.speed) { clearInterval(d.tick); d.tick = null; return; } sc.scrollTop += dd.speed; dragSelAt(dd.x, dd.y); }, 16);
});
document.addEventListener('touchmove', (e) => { if (press.drag) e.preventDefault(); }, { passive: false });
['pointerup', 'pointercancel'].forEach((ev) => document.addEventListener(ev, () => { clearTimeout(press.timer); press.timer = null; if (press.drag) { clearInterval(press.drag.tick); press.drag = null; } }));
document.addEventListener('contextmenu', (e) => { const tl = e.target.closest('.tile'); if (!tl || !selectable(tl)) return; e.preventDefault(); const m = byId.get(tl.dataset.i); if (m && !S.sel.has(m.id)) toggleSel(m, tl._list || S.list); });
$('#libbtn').addEventListener('click', (e) => { e.stopPropagation(); libMenu(); });
$('#lbprev').onclick = () => nextLb(-1); $('#lbnext').onclick = () => nextLb(1);
$('#tilesize').onclick = async () => { await setSetting({ tile: ((S.settings.tile != null ? S.settings.tile : 2) + 1) % 4 }); applyLook(); };
let qt; $('#q').addEventListener('input', () => { clearTimeout(qt); qt = setTimeout(() => { S.filt.q = $('#q').value; applyFilter(); showView('feed'); }, 220); });
function bindKeys() {
  document.addEventListener('keydown', (e) => {
    if (reel.on && !e.target.matches('input,textarea,select')) { if (reelKey(e)) { e.preventDefault(); return; } }
    if ($('#lb').classList.contains('on') && (e.key === 'm' || e.key === 'M') && !e.target.matches('input,textarea')) { ACT.mute(); return; }
    if (fr.on) { if (e.key === 'Escape' || e.key === ' ') { e.preventDefault(); stopFrame(); } return; }
    if (S.view === 'cal' && !$('#lb').classList.contains('on') && !$('.modal') && !e.target.matches('input,select,textarea') && (e.key === 'PageUp' || e.key === 'PageDown')) { calGo(e.key === 'PageDown' ? 1 : -1); return; }
    if ($('#wrapped').classList.contains('on') && e.key === 'Escape') { clearTimeout($('#wrapped')._tmr); $('#wrapped').classList.remove('on'); $('#wrapped').innerHTML = ''; return; }
    if ($('#lb').classList.contains('on')) {
      const k = e.key.toLowerCase();
      if (lb.vc && !e.target.matches('input') && !(e.key === 'ArrowLeft' || e.key === 'ArrowRight') || lb.vc && e.shiftKey) { if (lb.vc.key(e)) { e.preventDefault(); return; } }
      if (e.key === 'ArrowRight') nextLb(1); else if (e.key === 'ArrowLeft') nextLb(-1); else if (e.key === 'Escape') closeLb(); else if (e.key === ' ') { e.preventDefault(); togglePlay(); } else if (k === 'i') { $('#lb').classList.toggle('info'); renderAside(lb.list[lb.i]); } else if (k === 'f') toggleFav(lb.list[lb.i]); else if (k === 's') ACT.ovtoggle();
      return;
    }
    if (e.target.matches('input,select,textarea')) return;
    if (S.selecting && e.key === 'Escape' && !$('.modal')) { clearSel(); return; }
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'a' && (S.view === 'feed' || S.view === 'favs') && !$('.modal')) { e.preventDefault(); selectAll(true); return; }
    if (e.ctrlKey && /^[1-9]$/.test(e.key)) { const v = VIEWS.filter(([x]) => $(`nav button[data-v="${x}"]`))[+e.key - 1]; if (v) showView(v[0]); e.preventDefault(); }
    else if (e.ctrlKey && e.key.toLowerCase() === 'f') { e.preventDefault(); $('#q').focus(); }
    else if (e.key === 'F1') { e.preventDefault(); showKeys(); }
    else if (e.key === 'Escape') { const m = $('.modal'); if (m && !m.querySelector('#ring')) m.remove(); }
  });
}
// ---------------- Kalender (1.1.0) ----------------
const cal = { ym: null, day: null, dir: 1 };
const todayStr = () => { const n = new Date(); return `${n.getFullYear()}-${C.pad(n.getMonth() + 1)}-${C.pad(n.getDate())}`; };
function calData() {
  const items = S.index ? S.index.items : [];
  if (cal._src !== items) { const counts = {}; const byDay = new Map(); for (const m of items) { counts[m.day] = (counts[m.day] || 0) + 1; (byDay.get(m.day) || byDay.set(m.day, []).get(m.day)).push(m); } cal._src = items; cal.counts = counts; cal.byDay = byDay; }
  return cal;
}
function calGo(d) { const [y, m] = cal.ym; const k = y * 12 + (m - 1) + d; cal.dir = d; cal.ym = [Math.floor(k / 12), (k % 12) + 1]; cal.day = null; renderCal(); }
function calJump(day) { cal.dir = 1; cal.ym = [+day.slice(0, 4), +day.slice(5, 7)]; cal.day = day; showView('cal'); }
function thumbImg(m) { const im = new Image(); im.loading = 'lazy'; im.src = A.thumb(S.lib, m); im.onerror = () => { im.onerror = null; makeThumb(m).then((u) => u && (im.src = u)); }; return im; }
function renderCal() {
  const el = $('#cal'); const items = S.index ? S.index.items : [];
  if (!items.length) { el.innerHTML = `<div class="empty">${t('Nichts gefunden.')}</div>`; return; }
  const { counts, byDay } = calData();
  if (!cal.ym) { const n = new Date(); cal.ym = [n.getFullYear(), n.getMonth() + 1]; }
  const [y, mo] = cal.ym; const pre = `${y}-${C.pad(mo)}`; const en = getLang() === 'en';
  const weeks = C.calendarMonth(y, mo, counts); const max = Math.max(0, ...weeks.flat().map((c) => (c ? c.n : 0)));
  const years = [...new Set(items.map((m) => m.day.slice(0, 4)))].filter((x) => /^\d{4}$/.test(x)).sort();
  const mc = Array.from({ length: 12 }, (_, i) => { const p = `${y}-${C.pad(i + 1)}`; let s = 0; for (const k in counts) if (k.startsWith(p)) s += counts[k]; return s; }); const mmax = Math.max(...mc);
  const today = todayStr(); if (!cal.day) cal.day = [...byDay.keys()].filter((d) => d.startsWith(pre)).sort().pop() || null;
  const wd = wdShort();
  el.innerHTML = `<div class="calwrap"><div class="calL">
    <div class="calhead"><button class="ib2" data-act="calnav" data-d="-1">‹</button><h1 class="v">${MON()[mo - 1]} ${y}</h1><button class="ib2" data-act="calnav" data-d="1">›</button></div>
    <div class="row calyears"><span class="chip" data-act="caltoday">${t('Heute')}</span>${years.map((x) => `<span class="chip ${+x === y ? 'on' : ''}" data-act="calym" data-ym="${x}-${mo}">${x}</span>`).join('')}</div>
    <div class="calmonths">${mc.map((n, i) => `<i class="h${C.heatLevel(n, mmax)} ${i + 1 === mo ? 'cur' : ''}" data-act="calym" data-ym="${y}-${i + 1}" title="${MON()[i]}: ${nf(n)}">${C.MON_SHORT[i].slice(0, 3)}</i>`).join('')}</div>
    <div class="calgrid wd">${wd.map((d) => `<b>${d}</b>`).join('')}</div>
    <div class="calgrid days ${cal.dir > 0 ? 'in-r' : 'in-l'}">${weeks.flat().map((c) => (c ? `<div class="cd h${C.heatLevel(c.n, max)}${c.day === cal.day ? ' sel' : ''}${c.day === today ? ' today' : ''}" data-act="calday" data-d="${c.day}"><b>${c.d}</b>${c.n ? `<small>${c.n}</small>` : ''}</div>` : '<div class="cd blank"></div>')).join('')}</div>
    <p class="muted" style="font-size:12px">${Object.keys(counts).filter((k) => k.startsWith(pre)).length} ${t('Tage mit Fotos in diesem Monat')} · PgUp / PgDn</p>
  </div><div class="calR" id="calday"></div></div>`;
  $$('#cal .cd[data-d]').forEach((c) => { const ms = byDay.get(c.dataset.d); if (!ms) return; const m = ms.find((x) => x.t === 'p') || ms[0]; c.prepend(thumbImg(m)); });
  renderCalDay();
}
function renderCalDay() {
  const host = $('#calday'); if (!host) return; const { byDay } = calData(); const en = getLang() === 'en';
  const day = cal.day || todayStr(); const list = byDay.get(day) || [];
  host.innerHTML = `<h3 class="s" style="margin-top:6px">${fmtDay(day)}</h3>${list.length ? '' : `<p class="muted">${t('Keine Fotos an diesem Tag.')}</p>`}<div class="grid calday just"></div>
    <h3 class="s">🕰️ ${t('Damals & heute')} ${C.allowed('compare', S.ent) ? '' : '<span class="badge ghost">PRO</span>'}</h3><p class="muted" style="margin-top:-6px">${t('Diese Woche in früheren Jahren')}</p><div id="calcmp"></div>`;
  const g = $('.grid.calday', host); for (const m of list) { const tl = tileEl(m, list); g.appendChild(tl); loadTile(tl); }
  const cmp = $('#calcmp', host);
  if (!C.allowed('compare', S.ent)) { cmp.innerHTML = `<div class="card" data-act="pro" data-f="compare" style="cursor:pointer">${L(`Sieh dieselbe Woche aus allen Jahren nebeneinander.`, `See the same week from every year side by side.`)}</div>`; return; }
  const groups = C.sameWeekYears([...byDay.keys()].filter((d) => d.length === 10 && d.slice(0, 4) !== day.slice(0, 4)), day);
  if (!groups.length) { cmp.innerHTML = `<p class="muted">${L(`Aus dieser Woche gibt es nichts aus anderen Jahren.`, `Nothing from this week in other years.`)}</p>`; return; }
  for (const [yy, days] of groups) {
    const ms = days.flatMap((d) => byDay.get(d) || []); const n = +day.slice(0, 4) - +yy;
    const row = document.createElement('div'); row.className = 'cmprow';
    row.innerHTML = `<div class="cmph"><b>${yy}</b> <span class="muted">${t(Math.abs(n) === 1 ? 'Vor {0} Jahr' : 'Vor {0} Jahren', n)} · ${ms.length}</span></div><div class="strip"></div>`;
    const st = $('.strip', row); for (const m of ms.slice(0, 24)) { const tl = tileEl(m, ms); st.appendChild(tl); loadTile(tl); }
    cmp.appendChild(row);
  }
}

// ---------------- Bilderrahmen (1.1.0, Premium) ----------------
const fr = { on: false, i: 0, list: [], t: null, clk: null, lock: null };
async function startFrame() {
  if (!premium()) return premiumNeeded('frame');
  const items = S.index ? S.index.items : []; const ph = items.filter((m) => m.t === 'p' || S.lib === A.DEMO_ID);
  let l = S.settings.frameFavs ? ph.filter((m) => m.fav) : ph; if (!l.length) l = ph;
  if (!l.length) return toast(t('Nichts gefunden.'));
  fr.list = l.slice().sort(() => Math.random() - 0.5); fr.i = 0; fr.on = true;
  const f = $('#frame');
  f.innerHTML = `<div class="fl"></div><div class="fl"></div><div class="fcap"><div class="clock"></div><div class="fd"></div><div class="fa"></div></div><div class="fhint">${t('Tippen zum Beenden')} · Esc</div>`;
  f.classList.add('on'); f.classList.toggle('noclock', S.settings.frameClock === false);
  try { fr.lock = await navigator.wakeLock.request('screen'); } catch { fr.lock = null; }
  try { if (A.mode === 'native' && !document.fullscreenElement) await document.documentElement.requestFullscreen(); } catch { /* egal */ }
  frameNext(); frameClock(); fr.clk = setInterval(frameClock, 15000);
}
function frameClock() { const c = $('#frame .clock'); if (!c) return; const n = new Date(); c.textContent = `${C.pad(n.getHours())}:${C.pad(n.getMinutes())}`; }
function frameNext() {
  if (!fr.on) return; const m = fr.list[fr.i % fr.list.length]; fr.i++;
  const ls = $$('#frame .fl'); const cur = ls[fr.i % 2], old = ls[(fr.i + 1) % 2];
  cur.innerHTML = ''; const bl = thumbImg(m); bl.className = 'blur'; const im = new Image(); im.className = 'ph'; im.src = A.media(S.lib, m); im.onerror = () => { im.onerror = null; im.src = bl.src; };
  cur.append(bl, im); cur.classList.add('on'); old.classList.remove('on');
  const n = new Date().getFullYear() - +m.day.slice(0, 4);
  $('#frame .fd').textContent = fmtDay(m.day) + (n > 0 ? '  ·  ' + t(n === 1 ? 'Vor {0} Jahr' : 'Vor {0} Jahren', n) : '');
  $('#frame .fa').textContent = m.album || '';
  fr.t = setTimeout(frameNext, Math.max(4000, S.settings.slideMs || 5000) + 2000);
}
function stopFrame() {
  fr.on = false; clearTimeout(fr.t); clearInterval(fr.clk); const f = $('#frame'); f.classList.remove('on'); f.innerHTML = '';
  try { if (fr.lock) fr.lock.release(); } catch { /* egal */ } fr.lock = null;
  try { if (document.fullscreenElement) document.exitFullscreen(); } catch { /* egal */ }
}
$('#frame').addEventListener('click', () => stopFrame());
init().catch((e) => { console.error(e); document.body.insertAdjacentHTML('beforeend', `<div class="toast">${esc(e.message)}</div>`); });
// 1.4.1: Filterleiste mit dem Mausrad seitlich scrollen
(function chipWheel() { const c = document.getElementById('chips'); if (!c) return; c.addEventListener('wheel', (e) => { if (c.scrollWidth <= c.clientWidth || Math.abs(e.deltaX) > Math.abs(e.deltaY)) return; e.preventDefault(); c.scrollLeft += e.deltaY; }, { passive: false }); })();
