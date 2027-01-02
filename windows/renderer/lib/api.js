// Datenzugriff der Oberfläche – drei Betriebsarten:
//  native: Desktop-App (window.scNative aus preload.js)
//  web:    Handy-Ansicht über „Aufs Handy“ (nur lesen, fetch auf den PC-Server)
//  demo:   Beispiel-Bibliothek mit erzeugten Bildern (ohne eigene Fotos alles ausprobieren)
(function () {
  const N = window.scNative;
  const WEB = !N && /[?&]web=1/.test(location.search);
  const enc = (rel) => rel.split('/').map(encodeURIComponent).join('/');
  const ls = { get: (k, d) => { try { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; } catch { return d; } }, set: (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch { /* privat */ } } };
  const getJson = (u) => fetch(u, { cache: 'no-cache' }).then((r) => (r.ok ? r.json() : null)).catch(() => null);

  // ---------- Demo ----------
  const DEMO_ID = 'demo';
  const demoPalettes = [['#ff9a8b', '#ff6a88', '#ff99ac'], ['#4facfe', '#00f2fe', '#43e97b'], ['#f6d365', '#fda085', '#f093fb'], ['#a18cd1', '#fbc2eb', '#8fd3f4'], ['#30cfd0', '#330867', '#5ee7df'], ['#fccb90', '#d57eeb', '#e0c3fc'], ['#43e97b', '#38f9d7', '#f9f586'], ['#fa709a', '#fee140', '#f6d365']];
  const scenes = ['🏔️', '🌊', '🌅', '🎉', '🐶', '🍕', '🎸', '🏙️', '🌲', '🎂', '⚽', '🚗', '🌸', '❄️', '🏖️', '🎡'];
  let demoIndex = null;
  function demoBuild() {
    if (demoIndex) return demoIndex;
    const items = []; let seed = 7; const rnd = () => ((seed = (seed * 16807) % 2147483647) / 2147483647);
    const places = [[47.99, 9.11, 'Meßkirch'], [48.78, 9.18, 'Stuttgart'], [47.66, 9.18, 'Konstanz'], [48.14, 11.58, 'München'], [52.52, 13.40, 'Berlin'], [45.64, 10.69, 'Gardasee'], [47.27, 11.39, 'Innsbruck']];
    const albums = ['Urlaub am Gardasee (9.–13. Juli 2019)', 'Festival Stuttgart (21. Juli 2018)', 'Geburtstag', 'Schnee & Berge (Feb. 2021)', null, null, null];
    const now = new Date();
    for (let i = 0; i < 640; i++) {
      const daysAgo = Math.floor(Math.pow(rnd(), 1.6) * 365 * 7);
      const d = new Date(now.getTime() - daysAgo * 86400000 - Math.floor(rnd() * 86400000));
      const p = String; const pad = (n) => p(n).padStart(2, '0');
      const ds = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
      const it = { id: 'd' + i, rel: `Demo/IMG_${ds.replace(/\D/g, '').slice(0, 8)}_${1000 + i}.jpg`, t: rnd() < 0.18 ? 'v' : 'p', d: ds, day: ds.slice(0, 10), src: rnd() < 0.9 ? 'exif' : 'mtime', size: 1000000 + i, demo: i % demoPalettes.length, scene: scenes[i % scenes.length] };
      if (rnd() < 0.55) { const pl = places[Math.floor(rnd() * places.length)]; it.lat = +(pl[0] + (rnd() - 0.5) * 0.06).toFixed(4); it.lon = +(pl[1] + (rnd() - 0.5) * 0.08).toFixed(4); }
      if (rnd() < 0.12) it.o = 'demo';
      const al = albums[Math.floor(rnd() * albums.length)]; if (al) it.album = al;
      if (it.src === 'mtime') it.c = 'none';
      items.push(it);
    }
    items.sort((a, b) => (a.d < b.d ? 1 : -1));
    demoIndex = { id: DEMO_ID, root: 'Demo', scannedAt: new Date().toISOString(), items, snap: null, stats: { total: items.length } };
    return demoIndex;
  }
  const demoCache = new Map();
  // 1.2.1: Demo-Bilder in echten Formaten (hoch, quer, Panorama, quadratisch), damit „ganze Bilder“ sichtbar wird
  function demoRatio(it) { if (it.o) return 0.8; if (it.t === 'v') return 0.5625; return [0.8, 0.5625, 1.333, 1.5, 1, 0.75, 2.1][it.demo % 7]; }
  function demoImage(it, size) {
    const key = it.id + '_' + size; if (demoCache.has(key)) return demoCache.get(key);
    const c = document.createElement('canvas'); const w = size, h = Math.round(size / demoRatio(it)); c.width = w; c.height = h;
    const g = c.getContext('2d'); const pal = demoPalettes[it.demo];
    const gr = g.createLinearGradient(0, 0, w, h); gr.addColorStop(0, pal[0]); gr.addColorStop(0.55, pal[1]); gr.addColorStop(1, pal[2]); g.fillStyle = gr; g.fillRect(0, 0, w, h);
    g.globalAlpha = 0.25; for (let k = 0; k < 5; k++) { g.beginPath(); g.fillStyle = '#fff'; g.arc((k * 97 + it.size) % w, ((k * 53 + it.size) % h), w * (0.08 + k * 0.03), 0, 7); g.fill(); } g.globalAlpha = 1;
    g.font = `${Math.round(w * 0.38)}px "Segoe UI Emoji","Noto Color Emoji",sans-serif`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(it.scene, w / 2, h / 2);
    if (size > 400) { g.font = `600 ${Math.round(w * 0.045)}px system-ui`; g.fillStyle = 'rgba(0,0,0,.45)'; g.fillText(it.d.slice(0, 16), w / 2, h - w * 0.07); }
    const url = c.toDataURL('image/jpeg', 0.85); demoCache.set(key, url); return url;
  }
  function demoOverlay(size) {
    const key = 'ov' + size; if (demoCache.has(key)) return demoCache.get(key);
    const c = document.createElement('canvas'); c.width = size; c.height = Math.round(size * 1.25); const g = c.getContext('2d');
    g.fillStyle = 'rgba(0,0,0,.45)'; const y = c.height * 0.62; g.fillRect(0, y, size, size * 0.11);
    g.fillStyle = '#fff'; g.font = `600 ${Math.round(size * 0.06)}px system-ui`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText('Bester Tag 😍', size / 2, y + size * 0.055);
    const url = c.toDataURL('image/png'); demoCache.set(key, url); return url;
  }


  // ---------- Demo: Social-Daten (erfundene Namen) ----------
  let demoSocial = null;
  function demoSocialBuild() {
    if (demoSocial) return demoSocial;
    let seed = 11; const rnd = () => ((seed = (seed * 16807) % 2147483647) / 2147483647);
    const a = ['lena', 'max', 'mia', 'paul', 'emma', 'leon', 'sofia', 'noah', 'hanna', 'elias', 'lea', 'finn', 'marie', 'jonas', 'lina', 'ben'], b = ['.travel', '_photo', '.mtb', '_art', '.berlin', '.food', '_92', '.music', '.outdoor', '_official'];
    const now = Date.now(); const yr = 365 * 864e5;
    const mk = (n, salt) => Array.from({ length: n }, (_, i) => ({ n: a[(i * 7 + salt) % a.length] + b[(i * 3 + salt) % b.length] + (i > 150 ? i : ''), t: Math.round(now - Math.pow(rnd(), 1.4) * 6 * yr) })).sort((x, y) => y.t - x.t);
    const followers = mk(412, 1), following = mk(380, 1).map((p, i) => (i % 5 === 0 ? { ...p, n: p.n + '_x' } : p));
    const names = ['Anna Becker', 'Jonas Weber', 'Laura Schmid', 'Tim Fischer', 'Sarah Wagner', 'Lukas Hoffmann', 'Julia Klein', 'David Wolf'];
    const fr = Array.from({ length: 186 }, (_, i) => ({ n: names[i % 8] + (i >= 8 ? ' ' + (i + 1) : ''), t: Math.round(now - rnd() * 9 * yr) }));
    const th = (k, n) => Array.from({ length: n }, (_, i) => ({ id: 'demo/' + k + i, title: names[i % 8], n: 20 + Math.floor(rnd() * 900), first: now - 4 * yr * rnd() - yr, last: now - rnd() * yr, media: Math.floor(rnd() * 40), box: 'inbox' })).sort((x, y) => y.last - x.last);
    const sec = (cat, rel, title, n) => ({ rel, cat, title, n });
    demoSocial = { v: 2, exports: [
      { platform: 'insta', dir: 'instagram-demo', owner: 'demo.chronik', me: 'Demo Chronik', exportedAt: now - 30 * 864e5, people: { followers, following, closeFriends: followers.slice(0, 14), unfollowedByMe: mk(23, 4), pending: mk(6, 9) }, threads: th('i', 24),
        counts: { messages: 8420, chats: 24, likes: 12844, comments: 1532, posts: 318, stories: 2210, searches: 640, logins: 212, advertisers: 1460, adTopics: 88 },
        sections: [sec('connections', 'connections/followers_and_following/followers_1.html', 'Follower', 412), sec('connections', 'connections/followers_and_following/following.html', 'Gefolgt', 380), sec('your_instagram_activity', 'your_instagram_activity/likes/liked_posts.html', 'Gefällt mir-Angaben', 12844), sec('your_instagram_activity', 'your_instagram_activity/comments/post_comments_1.html', 'Kommentare', 1532), sec('your_instagram_activity', 'your_instagram_activity/media/posts_1.html', 'Beiträge', 318), sec('ads_information', 'ads_information/instagram_ads_and_businesses/advertisers_using_your_activity_or_information.html', 'Werbetreibende, die deine Aktivität nutzen', 1460), sec('logged_information', 'logged_information/recent_searches/profile_searches.html', 'Profilsuchen', 640), sec('security_and_login_information', 'security_and_login_information/login_and_profile_creation/login_activity.html', 'Anmeldeaktivität', 212)] },
      { platform: 'fb', dir: 'facebook-demo', owner: 'Demo Chronik', me: 'Demo Chronik', exportedAt: now - 29 * 864e5, people: { friends: fr, removedFriends: fr.slice(0, 31).map((p) => ({ ...p, n: p.n + ' (alt)' })), followers: fr.slice(0, 40), sentRequests: fr.slice(40, 52) }, threads: th('f', 18),
        counts: { messages: 15230, chats: 18, likes: 4210, comments: 2890, posts: 1840, stories: 0, searches: 380, logins: 940, advertisers: 2210, adTopics: 312 },
        sections: [sec('connections', 'connections/friends/your_friends.html', 'Deine Freunde', 186), sec('connections', 'connections/friends/removed_friends.html', 'Entfernte Freunde', 31), sec('your_facebook_activity', 'your_facebook_activity/posts/your_posts__check_ins__photos_and_videos_1.html', 'Deine Beiträge', 1840), sec('ads_information', 'ads_information/advertisers_using_your_activity_or_information.html', 'Werbetreibende', 2210), sec('logged_information', 'logged_information/search/your_search_history.html', 'Suchverlauf', 380)] },
    ] };
    return demoSocial;
  }
  function demoSection(ei, rel) {
    const x = demoSocialBuild().exports[ei]; const s = x.sections.find((y) => y.rel === rel) || { n: 0 }; const ppl = x.people.followers || x.people.friends;
    return { total: s.n, rows: Array.from({ length: Math.min(s.n, 300) }, (_, i) => ({ title: ppl[i % ppl.length].n, texts: /liked|comments/.test(rel) ? ['Demo-Eintrag ' + (i + 1)] : [], date: ppl[i % ppl.length].t })) };
  }
  function demoThread(ei, id) {
    const x = demoSocialBuild().exports[ei]; const th = x.threads.find((y) => y.id === id); const lines = ['Hey, wie geht’s? 😊', 'Gut und dir?', 'Schau mal das Foto 📷', 'Haha, genial!', 'Sehen wir uns am Wochenende?', 'Klar, bin dabei 👍'];
    return Array.from({ length: 30 }, (_, i) => ({ from: i % 2 ? x.me : th.title, text: lines[i % lines.length], t: th.last - (30 - i) * 36e5 * 7, media: [] }));
  }

  const API = {
    mode: N ? 'native' : WEB ? 'web' : 'demo',
    DEMO_ID,
    async info() { return N ? N.info() : { version: '1.0.0', web: WEB, store: false, systemDark: matchMedia('(prefers-color-scheme: dark)').matches }; },
    async settings() { return N ? N.settingsGet() : ls.get('sc_settings', {}); },
    async saveSettings(p) { if (N) return N.settingsSet(p); const s = { ...ls.get('sc_settings', {}), ...p }; ls.set('sc_settings', s); return s; },
    async skins() { return N ? N.skins() : getJson('shared/skins.json'); },
    async cities() { return N ? N.cities() : getJson('shared/cities.json'); },
    async libs() { return N ? N.libs() : WEB ? (await getJson('/api/libraries')) || [] : []; },
    async index(id) { if (id === DEMO_ID) return demoBuild(); return N ? N.index(id) : getJson('/api/index/' + id); },
    async favs(id) { if (id === DEMO_ID || WEB) return ls.get('sc_favs_' + id, WEB ? (await getJson('/api/favs/' + id)) || [] : []); return N.favs(id); },
    async setFavs(id, list) { if (N && id !== DEMO_ID) return N.setFavs(id, list); ls.set('sc_favs_' + id, list); return list; },
    async albums(id) { if (id === DEMO_ID || !N) return ls.get('sc_albums_' + id, []); return N.albums(id); },
    async setAlbums(id, list) { if (N && id !== DEMO_ID) return N.setAlbums(id, list); ls.set('sc_albums_' + id, list); return list; },
    saveShot: N && N.saveShot ? (name, url) => N.saveShot(name, url) : null,
    async clipWrite(t) { if (N && N.clipWrite) return N.clipWrite(t); try { await navigator.clipboard.writeText(t); } catch { /* */ } return true; },
    async syncLib(id) { return N && id !== DEMO_ID && N.syncLib ? N.syncLib(id) : { unchanged: true }; },
    async watchLib(id) { return N && N.watchLib ? N.watchLib(id && id !== DEMO_ID ? id : null) : false; },
    onLibChanged(fn) { if (N && N.onLibChanged) N.onLibChanged(fn); },
    async socialData(id, force) { if (id === DEMO_ID) return demoSocialBuild(); return N ? N.socialData(id, force) : null; },
    async socialSnapshots() { return N ? N.socialSnapshots() : []; },
    async socialCompare(key, at) { return N ? N.socialCompare(key, at) : { prev: null }; },
    async socialSection(id, ei, rel) { if (id === DEMO_ID) return demoSection(ei, rel); return N ? N.socialSection(id, ei, rel) : null; },
    async socialThread(id, ei, tid) { if (id === DEMO_ID) return demoThread(ei, tid); return N ? N.socialThread(id, ei, tid) : []; },
    async socialCsv(name, rows) { if (N) return N.socialCsv(name, rows); const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob(['\ufeff' + window.SCCore.toCsv(rows)], { type: 'text/csv' })); a.download = name + '.csv'; a.click(); return { ok: true }; },
    async snapData(id) { if (id === DEMO_ID) return null; return N ? N.snapData(id) : getJson('/api/snap/' + id); },
    media(lib, it) { if (lib === DEMO_ID) return it.o === 'demo' && false ? '' : demoImage(it, 1080); return N ? `sc://media/${lib}/${enc(it.rel)}` : `/m/${lib}/${enc(it.rel)}`; },
    overlay(lib, it) { if (!it.o) return null; if (lib === DEMO_ID) return demoOverlay(1080); return N ? `sc://media/${lib}/${enc(it.o)}` : `/m/${lib}/${enc(it.o)}`; },
    quick(lib, it) { return N && lib !== DEMO_ID && /\.jpe?g$/i.test(it.rel) ? `sc://quick/${lib}/${enc(it.rel)}` : null; },   // 1.4.1: Sofort-Vorschau aus EXIF
    thumb(lib, it) { if (lib === DEMO_ID) return demoImage(it, 300); return N ? `sc://thumb/${lib}/${it.id}.jpg` : `/t/${lib}/${it.id}.jpg`; },
    async thumbMissing(lib) { return N && lib !== DEMO_ID ? N.thumbMissing(lib) : []; },
    async thumbNative(lib, ids) { return N && lib !== DEMO_ID ? N.thumbNative(lib, ids) : { ok: [], fail: ids }; },
    async ratios(lib) { return N && lib !== DEMO_ID ? N.ratios(lib) : {}; },
    async saveThumb(lib, id, dataUrl) { if (N && lib !== DEMO_ID) return N.saveThumb(lib, id, dataUrl); return false; },
    canWrite: !!N,
  };
  // Restliche Desktop-Funktionen 1:1 durchreichen
  if (N) for (const k of ['pickFolder', 'addLib', 'renameLib', 'changeLib', 'removeLib', 'scan', 'stop', 'showFile', 'trashDelete', 'openFile', 'openLink', 'repairList', 'repair', 'sortCopy', 'duplicates', 'phoneStart', 'phoneStop', 'storeState', 'storeBuy', 'storeTips', 'storeTip', 'storeReview', 'onProgress']) API[k] = N[k];
  else { API.storeState = async () => ({ store: false, owned: [], products: [], ent: { premium: false, packs: ['free'] } }); API.storeTips = async () => ({ store: false, products: [] }); API.storeTip = async () => ({ ok: false }); API.storeReview = async () => ({ ok: false }); API.onProgress = () => {}; API.openLink = (u) => window.open(u, '_blank'); }
  window.SCApi = API;
})();
