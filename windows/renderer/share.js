/* Snap Chronik 1.4.2 · §8/§9 der Zentralen Regeln: Screenshot, Aufnahme, Teilen, Screenshots-Ordner in der Kopfleiste.
   Ablage: Bilder\Flondy\Snap Chronik\(Screenshots|Aufnahmen|Teilen). Nichts wird hochgeladen. */
(function () {
  'use strict';
  const N = window.scNative || null;
  const CAP = N && N.cap;
  const $ = (s, r = document) => r.querySelector(s);
  const reduce = () => document.body.classList.contains('reduce');
  const LINKS = {
    play: 'https://play.google.com/store/apps/details?id=dev.flondy.snap',
    ms: 'https://apps.microsoft.com/detail/9P41QXND4DGM',
    flondy: 'https://flondy.github.io/app-store/',
  };
  const withUtm = (url, medium) => url + (url.includes('?') ? '&' : '?') + 'utm_source=app_share&utm_medium=' + encodeURIComponent(medium);
  const STORE_IMGS = ['share/store_1.jpg', 'share/store_2.jpg', 'share/store_3.jpg'];
  const ICON = {
    cam: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M9 4h6l1.5 2H20a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h3.5L9 4zm3 4.5a4.5 4.5 0 1 0 0 9 4.5 4.5 0 0 0 0-9zm0 2a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5z"/></svg>',
    rec: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="5.5" fill="currentColor"/><circle cx="12" cy="12" r="9.5" fill="none" stroke="currentColor" stroke-width="2"/></svg>',
    share: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M18 16a3 3 0 0 0-2.4 1.2l-6.7-3.4a3 3 0 0 0 0-1.6l6.7-3.4A3 3 0 1 0 15 7c0 .3 0 .5.1.8L8.4 11.2a3 3 0 1 0 0 3.6l6.7 3.4A3 3 0 1 0 18 16z"/></svg>',
    dir: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M3 6a2 2 0 0 1 2-2h4.2l2 2H19a2 2 0 0 1 2 2v1H3V6zm0 4h18v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-8z"/></svg>',
    more: '<svg viewBox="0 0 24 24"><circle cx="5" cy="12" r="2" fill="currentColor"/><circle cx="12" cy="12" r="2" fill="currentColor"/><circle cx="19" cy="12" r="2" fill="currentColor"/></svg>',
  };
  const SEEN_KEY = 'capSeen';
  let seen = 0;

  // ---------- Kopfleiste ----------
  function buildBar() {
    const hd = $('header'); if (!hd || $('#tbx') || !CAP) return;   // Handy-Ansicht im Browser (WLAN): ohne Kopfleisten-Knöpfe
    const box = document.createElement('div'); box.id = 'tbx'; box.className = 'tbx';
    box.innerHTML = `<button id="tb_shot" class="tbb" aria-label="${t('Screenshot')}" title="${t('Screenshot')} (Strg+F12)">${ICON.cam}</button>`
      + `<button id="tb_rec" class="tbb tb-wide" aria-label="${t('Aufnahme')}" title="${t('Aufnahme')}">${ICON.rec}<b class="rect"></b></button>`
      + `<button id="tb_share" class="tbb" aria-label="${t('App teilen')}" title="${t('App teilen')}">${ICON.share}</button>`
      + `<button id="tb_dir" class="tbb tb-wide" aria-label="${t('Screenshots-Ordner')}" title="${t('Screenshots-Ordner')}">${ICON.dir}<i class="cnt" hidden></i></button>`
      + `<button id="tb_more" class="tbb" aria-label="${t('Mehr')}" title="${t('Mehr')}" aria-haspopup="menu">${ICON.more}</button>`;
    const ref = $('#tilesize'); if (ref) hd.insertBefore(box, ref); else hd.appendChild(box);
    $('#tb_shot').onclick = takeShot;
    $('#tb_rec').onclick = () => (REC.mr ? stopRec() : recDialog());
    $('#tb_share').onclick = () => openShare();
    $('#tb_dir').onclick = openDir;
    $('#tb_more').onclick = (e) => { e.stopPropagation(); moreMenu(); };
    refreshCount();
  }
  function moreMenu() {
    document.querySelectorAll('.tbmenu').forEach((m) => m.remove());
    const m = document.createElement('div'); m.className = 'tbmenu'; m.setAttribute('role', 'menu');
    m.innerHTML = `<button data-k="shot" class="tb-phone">${ICON.cam}<span>${t('Screenshot')}</span></button>`
      + `<button data-k="share" class="tb-phone">${ICON.share}<span>${t('App teilen')}</span></button>`
      + `<button data-k="rec" class="tb-narrow">${ICON.rec}<span>${REC.mr ? t('Aufnahme beenden') : t('Aufnahme')}</span></button>`
      + `<button data-k="dir" class="tb-narrow">${ICON.dir}<span>${t('Screenshots-Ordner')}</span></button>`
      + `<button data-k="priv">🔒<span>${t('Privater Bereich')}</span></button>`
      + `<button data-k="f916">📱<span>${t('Werbeformat')} 9:16</span></button>`
      + `<button data-k="f45">🖼️<span>${t('Werbeformat')} 4:5</span></button>`
      + `<button data-k="fnorm">🖥️<span>${t('Normale Fenstergröße')}</span></button>`;
    document.body.appendChild(m);
    const r = $('#tb_more').getBoundingClientRect(); m.style.top = (r.bottom + 6) + 'px'; m.style.right = Math.max(8, innerWidth - r.right) + 'px';
    const close = () => { m.remove(); document.removeEventListener('click', close); };
    setTimeout(() => document.addEventListener('click', close), 0);
    m.addEventListener('click', (e) => {
      const b = e.target.closest('button'); if (!b) return; close();
      const k = b.dataset.k;
      if (k === 'shot') return setTimeout(takeShot, 150);
      if (k === 'priv') return window.SCPrivate && window.SCPrivate.open();
      if (k === 'share') return openShare();
      if (k === 'rec') return REC.mr ? stopRec() : recDialog();
      if (k === 'dir') return openDir();
      if (CAP) CAP.format(k === 'f916' ? '9:16' : k === 'f45' ? '4:5' : 'normal');
    });
    const first = m.querySelector('button:not([hidden])'); if (first) first.focus();
  }
  async function refreshCount() {
    if (!CAP) return;
    try {
      const s = await N.settingsGet(); seen = +(s && s[SEEN_KEY]) || 0;
      const list = await CAP.list(); const n = list.filter((f) => f.t > seen).length;
      const c = $('#tb_dir .cnt'); if (c) { c.hidden = !n; c.textContent = n > 99 ? '99+' : String(n); }
    } catch { /* */ }
  }
  async function markSeen() { if (!CAP) return; seen = Date.now(); try { await N.settingsSet({ [SEEN_KEY]: seen }); } catch { /* */ } refreshCount(); }
  async function openDir() { if (!CAP) return toast(t('Nur in der Windows-App')); const r = await CAP.openDir(); if (!r || !r.ok) toast(t('Ordner konnte nicht geöffnet werden')); markSeen(); }

  // ---------- Screenshot ----------
  function flash() { if (reduce()) return; const f = document.createElement('div'); f.className = 'capflash'; document.body.appendChild(f); setTimeout(() => f.remove(), 450); }
  function savedHint(title, r) {
    document.querySelectorAll('.caphint').forEach((x) => x.remove());
    const h = document.createElement('div'); h.className = 'caphint';
    h.innerHTML = `<b>${esc(title)}</b><small>${esc(r.video ? t('Neben deinen Screenshots gespeichert.') : t('Auch in der Zwischenablage, mit Strg+V einfügen.'))}</small><div class="row"><button class="btn" data-k="share">🔗 ${t('Teilen')}</button><button class="btn" data-k="open">📁 ${t('Im Ordner zeigen')}</button></div>`;
    document.body.appendChild(h);
    const tm = setTimeout(() => h.remove(), 6500);
    h.addEventListener('click', (e) => { const b = e.target.closest('button'); if (!b) return; clearTimeout(tm); h.remove(); if (b.dataset.k === 'open') CAP.show(r.rel); else openShare([r.rel]); });
    refreshCount();
  }
  async function takeShot() {
    if (!CAP) return toast(t('Nur in der Windows-App'));
    document.querySelectorAll('.caphint,.tbmenu').forEach((x) => x.remove());
    await new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r)));
    const r = await CAP.shot().catch(() => null);
    if (!r || !r.ok) return toast(t('Screenshot nicht möglich'));
    flash(); savedHint('📷 ' + t('Screenshot gespeichert'), r);
  }

  // ---------- Aufnahme ----------
  const REC = { mr: null, chunks: [], t0: 0, timer: null, ext: 'mp4', fmt: 'normal' };
  function recDialog() {
    if (!CAP) return toast(t('Nur in der Windows-App'));
    const m = modal(`<h3>⏺ ${t('Aufnahme')}</h3><p class="muted">${t('Nimm die App oder den ganzen Bildschirm auf, zum Beispiel für Werbevideos. Stoppen mit demselben Knopf.')}</p>
      <div class="lbl" style="margin-top:12px">${t('Was aufnehmen?')}</div>
      <div class="row segs" data-g="mode"><button class="chip on" data-v="window">🪟 ${t('App-Fenster')}</button><button class="chip" data-v="screen">🖥️ ${t('Ganzer Bildschirm')}</button></div>
      <div class="lbl" style="margin-top:12px">${t('Werbeformat')}</div>
      <div class="row segs" data-g="fmt"><button class="chip on" data-v="normal">${t('Normal')}</button><button class="chip" data-v="9:16">📱 9:16</button><button class="chip" data-v="4:5">🖼️ 4:5</button></div>
      <label class="row" style="margin-top:12px;gap:8px"><input type="checkbox" id="rec_cd" checked> ${t('Countdown 3, 2, 1')}</label>
      <div class="row" style="margin-top:18px;justify-content:flex-end"><button class="btn" data-k="cancel">${t('Abbrechen')}</button><button class="btn pri" data-k="go">⏺ ${t('Aufnahme starten')}</button></div>`);
    m.classList.add('capmodal');
    m.addEventListener('click', (e) => {
      const c = e.target.closest('.segs .chip'); if (c) { c.parentElement.querySelectorAll('.chip').forEach((x) => x.classList.toggle('on', x === c)); return; }
      const b = e.target.closest('[data-k]'); if (!b) return;
      if (b.dataset.k === 'cancel') return m.remove();
      const mode = m.querySelector('[data-g=mode] .on').dataset.v, fmt = m.querySelector('[data-g=fmt] .on').dataset.v, cd = m.querySelector('#rec_cd').checked;
      m.remove(); startRec(mode, fmt, cd);
    });
  }
  async function countdown() {
    const o = document.createElement('div'); o.className = 'capcount'; document.body.appendChild(o);
    for (const n of [3, 2, 1]) { o.textContent = n; o.classList.remove('pop'); void o.offsetWidth; o.classList.add('pop'); await new Promise((r) => setTimeout(r, 900)); }
    o.remove(); await new Promise((r) => setTimeout(r, 150));
  }
  async function startRec(mode, fmt, cd) {
    try {
      REC.fmt = fmt; if (fmt !== 'normal') { await CAP.format(fmt); await new Promise((r) => setTimeout(r, 500)); }
      if (cd) await countdown();
      await CAP.recMode(mode);
      const stream = await navigator.mediaDevices.getDisplayMedia({ video: { frameRate: 60 }, audio: false });
      const types = ['video/mp4;codecs=avc1.640033', 'video/mp4;codecs=avc1', 'video/mp4', 'video/webm;codecs=vp9', 'video/webm'];
      const type = types.find((x) => window.MediaRecorder && MediaRecorder.isTypeSupported(x)) || '';
      REC.ext = type.startsWith('video/mp4') ? 'mp4' : 'webm'; REC.chunks = [];
      const mr = new MediaRecorder(stream, { mimeType: type || undefined, videoBitsPerSecond: 16000000 });
      mr.ondataavailable = (e) => { if (e.data && e.data.size) REC.chunks.push(e.data); };
      mr.onstop = async () => {
        stream.getTracks().forEach((x) => x.stop());
        const blob = new Blob(REC.chunks, { type: type || 'video/webm' }); REC.chunks = [];
        const res = await CAP.recSave(await blob.arrayBuffer(), REC.ext);
        if (REC.fmt !== 'normal') CAP.format('normal');
        if (res && res.ok) savedHint(`⏺ ${t('Aufnahme gespeichert')} · ${Math.max(1, Math.round(blob.size / 1e6))} MB ${REC.ext.toUpperCase()}`, { ...res, video: true }); else toast(t('Aufnahme nicht möglich'));
      };
      stream.getVideoTracks()[0].onended = () => stopRec();
      mr.start(1000); REC.mr = mr; REC.t0 = Date.now();
      document.body.classList.add('recording');
      const lab = $('#tb_rec .rect'); const b = $('#tb_rec'); if (b) { b.title = t('Aufnahme beenden'); b.setAttribute('aria-label', t('Aufnahme beenden')); }
      REC.timer = setInterval(() => { const s = Math.floor((Date.now() - REC.t0) / 1000); if (lab) lab.textContent = `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`; }, 500);
    } catch (e) { if (REC.fmt !== 'normal') CAP.format('normal'); toast(t('Aufnahme nicht möglich') + (e && e.message ? ': ' + e.message : '')); }
  }
  function stopRec() {
    if (!REC.mr) return; const mr = REC.mr; REC.mr = null;
    clearInterval(REC.timer); document.body.classList.remove('recording');
    const lab = $('#tb_rec .rect'); if (lab) lab.textContent = '';
    const b = $('#tb_rec'); if (b) { b.title = t('Aufnahme'); b.setAttribute('aria-label', t('Aufnahme')); }
    try { mr.stop(); } catch { /* */ }
  }

  // ---------- Teilen-Ansicht ----------
  // 1.5.0 (§13): wichtigste Funktionen (gleiche Liste wie Android ShareText.FEATURES, nur wahre Aussagen, echte Screenshots)
  const FEATURES = [
    ['days', '🗓️', 'Zeitreise nach Tagen', 'Alle Fotos und Videos nach Tagen sortiert, mit Zeitleiste und Kompaktansicht.', 'share/store_1.jpg'],
    ['cal', '📅', 'Kalender und Damals', 'Jeder Tag im Kalender, dazu Erinnerungen aus früheren Jahren.', 'share/store_2.jpg'],
    ['map', '🗺️', 'Fotos auf der Karte', 'Fotos mit Ort auf der Karte, Ortsnamen auch offline.', 'share/store_3.jpg'],
    ['snap', '👻', 'Snapchat-Export lesen', 'Liest deine Snapchat-Memories samt Datum und Ort aus dem Export.', null],
    ['wrapped', '🎬', 'Jahresrückblick', 'Dein Jahr als Rückblick mit den schönsten Momenten.', null],
    ['private', '🔒', 'Privat und offline', 'Läuft lokal ohne Konto und Cloud, mit privatem Bereich und PIN.', null],
  ];
  const feats = () => { const k = (S.settings.shareFeatures || []).filter((x) => FEATURES.some((f) => f[0] === x)); return (k.length ? k : FEATURES.slice(0, 3).map((f) => f[0])).map((x) => FEATURES.find((f) => f[0] === x)); };
  const adTag = () => S.settings.adTag !== false;
  const TPL = () => [
    ['short', t('Kurz'), t('Schau dir Snap Chronik an: {1}. {0}')],
    ['happy', t('Begeistert'), t('Ich liebe Snap Chronik! Meine Fotos und Snaps als Zeitreise, komplett privat. Mit dabei: {1}. Probier es aus: {0}')],
    ['facts', t('Sachlich'), t('Snap Chronik zeigt Fotos, Videos und Snapchat-Exporte als Chronik. {1}. Läuft lokal, ohne Konto: {0}')],
  ];
  const tplText = (k, link) => { const tp = TPL().find((x) => x[0] === k) || TPL()[0]; return tp[2].replace('{1}', feats().map((f) => t(f[2])).join(', ')).replace('{0}', link) + (adTag() ? ' ' + t('#Werbung') : ''); };
  const TARGETS = [
    ['wa', '💬', 'WhatsApp'], ['fb', '📘', 'Facebook'], ['x', '✖️', 'X'], ['threads', '🧵', 'Threads'], ['tg', '✈️', 'Telegram'], ['mail', '✉️', null], ['copy', '🔗', null],
    ['qr', '▦', null], ['img', '🖼️', null], ['folder', '📁', null],
  ];
  const targetName = (k) => ({ mail: t('E-Mail'), copy: t('Link kopieren'), qr: t('QR-Code'), img: t('Bild kopieren'), folder: t('Im Ordner zeigen') }[k]);
  const SH = { sel: [], tpl: 'short', link: 'play', card: 'feed', feat: 'days', tab: 'share', items: [] };
  const srcOf = (it) => (it.store ? it.rel : 'sc://shots/' + it.rel.split('/').map(encodeURIComponent).join('/'));
  const Qs = () => (window.SCQuest ? SCQuest.norm(S.settings.quest) : { xp: 0 });

  async function openShare(pre) {
    document.querySelectorAll('.sharebox').forEach((x) => x.closest('.modal').remove());
    let own = []; try { own = CAP ? await CAP.list() : []; } catch { /* */ }
    const store = STORE_IMGS.map((rel, i) => ({ rel, name: 'Store ' + (i + 1), store: true, video: false }));
    SH.items = own.filter((x) => x.kind !== 'Teilen' && x.kind !== 'Werbung').map((x) => ({ ...x, store: false })).concat(store);
    const ownImgs = SH.items.filter((x) => !x.store && !x.video);
    SH.sel = pre && pre.length ? pre.slice(0, 6) : (ownImgs.length ? ownImgs.slice(0, 3) : store.slice(0, 3)).map((x) => x.rel);
    SH.link = 'ms';   // Windows-App: zuerst der Microsoft Store
    SH.tab = 'share';
    const q = Qs(), Q = window.SCQuest, ri = Q ? Q.rankIndex(q.xp) : 0, rk = Q ? Q.RANKS[ri] : ['Fan', '🙂'];
    const m = modal(`<div class="sharebox ${reduce() ? '' : 'anim'}">
      <div class="shhead"><h3>🔗 ${t('App teilen')}</h3><button class="ib" data-k="close" aria-label="${t('Schließen')}">✕</button></div>
      ${Q ? `<button class="shrank" data-k="quest"><span>${rk[1]}</span><div><b>${esc(t(rk[0]))} · ${q.xp} XP</b><div class="qbar"><i style="width:${Math.round(Q.progress(q.xp) * 100)}%"></i></div></div><em>🏆 ${t('Belohnungen')}</em></button>` : ''}
      <div class="row segs shtabs" data-g="tab"><button class="chip on" data-v="share">📤 ${t('Teilen')}</button><button class="chip" data-v="ads">🖼️ ${t('Fertige Werbung')}</button><button class="chip" data-v="flondy">🧡 ${t('Alle Flondy-Apps')}</button></div>
      <div class="shpane" data-p="share">
      <div class="shcard s1"><img class="shicon" src="icon.png" alt=""><div><b>Snap Chronik</b><p>${t('Deine Fotos als Zeitreise, lokal und privat.')}</p>
        <div class="row shchips" id="sh_fchips"></div>
        <small class="muted">Google Play · Microsoft Store</small></div></div>
      <div class="shsec s2"><div class="lbl">${t('Funktionen im Text')}</div><div class="row shfeat" id="sh_feat"></div></div>
      <div class="shsec s2"><div class="lbl">${t('Bilder auswählen')} <small class="muted" id="sh_n"></small></div><div class="shgal" id="sh_gal"></div><small class="muted">${t('Klicken wählt an oder ab, Doppelklick zeigt das Bild groß.')}</small></div>
      <div class="shgrid s3">
        <div class="shsec"><div class="lbl">${t('Teilen-Karte')}</div>
          <div class="row segs" data-g="card"><button class="chip" data-v="feed">${t('Feed 4:5')}</button><button class="chip" data-v="story">${t('Story 9:16')}</button><button class="chip" data-v="feature">${t('Funktion teilen')}</button><button class="chip" data-v="none">${t('Ohne Karte')}</button></div>
          <div class="row segs" data-g="feat" id="sh_featcard" hidden>${FEATURES.map((f) => `<button class="chip" data-v="${f[0]}">${f[1]} ${esc(t(f[2]))}</button>`).join('')}</div>
          <div class="row" id="sh_styles"></div>
          <canvas id="sh_cv" class="shcv"></canvas></div>
        <div class="shsec"><div class="lbl">${t('Nachricht')}</div>
          <div class="row segs" data-g="tpl">${TPL().map(([k, n]) => `<button class="chip" data-v="${k}">${esc(n)}</button>`).join('')}</div>
          <textarea id="sh_txt" rows="4"></textarea>
          <label class="row" style="gap:8px;margin-top:6px;font-size:12px;cursor:pointer"><input type="checkbox" id="sh_ad" ${adTag() ? 'checked' : ''}> ${t('#Werbung anhängen (bei Belohnungen fürs Teilen vorgeschrieben)')}</label>
          <div class="lbl" style="margin-top:8px">${t('Link zu')}</div>
          <div class="row segs" data-g="link"><button class="chip" data-v="play">Google Play</button><button class="chip" data-v="ms">Microsoft Store</button><button class="chip" data-v="flondy">Flondy Store</button></div></div>
      </div>
      <div class="shsec s4"><div class="lbl">${t('Ziel wählen')}</div><div class="shtargets">${TARGETS.map(([k, ic, n]) => `<button class="shtile" data-t="${k}"><span>${ic}</span><b>${esc(n || targetName(k))}</b></button>`).join('')}</div>
        <small class="muted">${t('Teilen ist freiwillig. Alles in der App funktioniert auch ohne Teilen.')}</small></div>
      </div>
      <div class="shpane" data-p="ads" hidden></div>
    </div>`);
    m.classList.add('sharemodal');
    const box = m.querySelector('.sharebox');
    const setSeg = (g, v) => box.querySelectorAll(`[data-g=${g}] .chip`).forEach((c) => c.classList.toggle('on', c.dataset.v === v));
    const text = () => box.querySelector('#sh_txt');
    const fillText = () => { text().value = tplText(SH.tpl, withUtm(LINKS[SH.link], 'text')); };
    const renderFeat = () => {
      const on = feats().map((f) => f[0]);
      box.querySelector('#sh_fchips').innerHTML = feats().map((f) => `<span class="chip">${f[1]} ${esc(t(f[2]))}</span>`).join('');
      box.querySelector('#sh_feat').innerHTML = FEATURES.map((f) => `<button class="chip${on.includes(f[0]) ? ' on' : ''}" data-f="${f[0]}">${f[1]} ${esc(t(f[2]))}</button>`).join('');
    };
    const renderStyles = () => {
      const st = S.settings.cardStyle || 'std', ri2 = window.SCQuest ? SCQuest.rankIndex(Qs().xp) : 0;
      box.querySelector('#sh_styles').innerHTML = SH.card === 'none' || !window.SCQuest ? '' : SCQuest.CARD_STYLES.map(([k, n, r]) => `<button class="chip${st === k ? ' on' : ''}" data-st="${k}">${r <= ri2 ? '' : '🔒 '}${esc(t(n))}</button>`).join('');
      box.querySelector('#sh_featcard').hidden = SH.card !== 'feature';
    };
    setSeg('card', SH.card); setSeg('tpl', SH.tpl); setSeg('link', SH.link); setSeg('feat', SH.feat); fillText(); renderFeat(); renderStyles();
    renderGal(box); drawCard(box);
    box.addEventListener('click', async (e) => {
      const seg = e.target.closest('.segs .chip');
      if (seg) {
        const g = seg.parentElement.dataset.g; SH[g] = seg.dataset.v; setSeg(g, seg.dataset.v);
        if (g === 'tab') { box.querySelector('[data-p=share]').hidden = SH.tab !== 'share'; const ap = box.querySelector('[data-p=ads]'); ap.hidden = SH.tab === 'share'; if (SH.tab !== 'share') renderAds(ap, SH.tab === 'ads' ? 'snap-chronik' : 'flondy'); return; }
        if (g === 'tpl' || g === 'link') fillText(); if (g === 'card') renderStyles(); if (g === 'card' || g === 'link' || g === 'feat') drawCard(box); return;
      }
      const f = e.target.closest('[data-f]'); if (f) { const on = feats().map((x) => x[0]); const k = f.dataset.f; const n = on.includes(k) ? on.filter((x) => x !== k) : on.concat(k); await setSetting({ shareFeatures: n.length ? n : [k] }); renderFeat(); fillText(); return; }
      const sb = e.target.closest('[data-st]'); if (sb) { const k = sb.dataset.st; if (window.SCQuest && !SCQuest.styleUnlocked(k, Qs().xp)) return toast('🔒 ' + t('Wird mit einem höheren Rang frei')); await setSetting({ cardStyle: k }); renderStyles(); drawCard(box); return; }
      const gg = e.target.closest('.shg'); if (gg) { const rel = gg.dataset.rel; const i = SH.sel.indexOf(rel); if (i >= 0) SH.sel.splice(i, 1); else SH.sel.push(rel); renderGal(box); drawCard(box); return; }
      const tl = e.target.closest('.shtile'); if (tl) return doTarget(tl.dataset.t, box, m);
      if (e.target.closest('[data-k=quest]')) { m.remove(); return window.SCQuestUI && SCQuestUI.open(); }
      if (e.target.closest('[data-k=close]')) m.remove();
    });
    box.querySelector('#sh_ad').onchange = async (e) => { await setSetting({ adTag: e.target.checked }); fillText(); };
    box.addEventListener('dblclick', (e) => { const g = e.target.closest('.shg'); if (!g) return; const it = SH.items.find((x) => x.rel === g.dataset.rel); if (it) bigView(it); });
    markSeen();
  }
  // ---------- 1.5.0: Reiter „Fertige Werbung“ / „Alle Flondy-Apps“ ----------
  const ADS_INDEX = 'https://flondy.github.io/app-store/werbung/index.json';
  const BUILTIN = [['snap-chronik', 'werbung/feed_1.jpg', 1080, 1350], ['snap-chronik', 'werbung/feed_2.jpg', 1080, 1350], ['snap-chronik', 'werbung/feed_3.jpg', 1080, 1350], ['snap-chronik', 'werbung/feed_4.jpg', 1080, 1350], ['snap-chronik', 'werbung/story_1.jpg', 1080, 1920], ['flondy', 'werbung/flondy_1.jpg', 1080, 1350]]
    .map(([app, u, w, h]) => ({ app, type: h > w * 1.5 ? 'story' : 'feed', lang: 'de', url: u, thumb: u, w, h, video: false }));
  let adsCache = null;
  async function loadAds() {
    if (adsCache) return adsCache;
    try {
      const r = await fetch(ADS_INDEX, { cache: 'no-cache' }); if (!r.ok) throw new Error(r.status); const d = await r.json(); const base = d.base || 'https://flondy.github.io/app-store/';
      adsCache = d.items.filter((i) => i.type !== 'screenshot').map((i) => ({ app: i.app, type: i.type, lang: i.lang || '', url: base + i.url, thumb: base + (i.thumb || i.url), w: i.w, h: i.h, video: i.type === 'video' || /\.mp4$/.test(i.url) }));
    } catch { adsCache = null; }
    return adsCache;
  }
  const pickAds = (all, app) => { const lang = window.getLang ? getLang() : 'de'; const l = all.filter((x) => x.app === app); return l.filter((x) => x.lang === lang).concat(l.filter((x) => !x.lang), l.filter((x) => x.lang && x.lang !== lang)); };
  async function renderAds(pane, app) {
    pane.innerHTML = `<p class="muted">${t('Lädt …')}</p>`;
    const all = await loadAds(); const offline = !all; const list = offline ? BUILTIN.filter((x) => x.app === app) : pickAds(all, app);
    const sel = [];
    pane.innerHTML = `<p class="muted">${app === 'flondy' ? t('Werbung für alle Apps von Flondy Dev.') : t('Fertige Werbegrafiken und Story-Videos für Snap Chronik. Klicken wählt aus, Doppelklick zeigt sie groß.')}</p>
      ${offline ? `<p class="muted">📴 ${t('Ohne Internet: eingebaute Auswahl')}</p>` : ''}
      <div class="adgrid">${list.map((a, i) => `<button class="adt" data-i="${i}" style="aspect-ratio:${a.w || 4}/${a.h || 5}"><img src="${esc(a.thumb)}" alt="" loading="lazy">${a.video ? '<i class="pl">▶</i>' : ''}</button>`).join('')}</div>
      <div class="row" style="gap:8px;margin-top:10px"><button class="btn pri" data-a="share" disabled>📤 ${t('Teilen')}</button><button class="btn" data-a="save" disabled>💾 ${t('Speichern')}</button></div>`;
    const upd = () => { pane.querySelectorAll('.adt').forEach((b) => { const n = sel.indexOf(+b.dataset.i); b.classList.toggle('on', n >= 0); b.querySelector('.nr')?.remove(); if (n >= 0) b.insertAdjacentHTML('beforeend', `<b class="nr">${n + 1}</b>`); }); pane.querySelectorAll('[data-a]').forEach((b) => { b.disabled = !sel.length; }); };
    pane.onclick = async (e) => {
      const b = e.target.closest('.adt'); if (b) { const i = +b.dataset.i; const k = sel.indexOf(i); if (k >= 0) sel.splice(k, 1); else sel.push(i); return upd(); }
      const a = e.target.closest('[data-a]'); if (!a || !sel.length) return;
      const chosen = sel.map((i) => list[i]);
      if (!N || !N.adsSave) return toast(t('Nur in der Windows-App'));
      const saved = await N.adsSave(chosen.map((x) => x.url));
      if (!saved.length) return toast(t('Speichern nicht möglich'));
      if (a.dataset.a === 'save') { toast('💾 ' + t('{0} gespeichert', saved.length)); CAP.show(saved[0]); return; }
      const txt = tplText('short', withUtm(LINKS.ms, 'werbung'));
      if (saved.length === 1 && /\.jpe?g$/i.test(saved[0])) await CAP.copyImage(saved[0]); else CAP.show(saved[0]);
      await CAP.copyText(txt);
      toast('🖼️ ' + (saved.length === 1 && /\.jpe?g$/i.test(saved[0]) ? t('Grafik kopiert, mit Strg+V einfügen. Der Text ist auch kopiert.') : t('Gespeichert, der Ordner ist offen. Der Text ist kopiert.')));
      if (window.SCQuestUI) SCQuestUI.act('share', 'ads', chosen.some((x) => x.h > x.w * 1.5) ? ['storycard'] : []);
    };
    pane.ondblclick = (e) => { const b = e.target.closest('.adt'); if (!b) return; const ad = list[+b.dataset.i]; const mm = modal(`<div class="shbig">${ad.video ? `<video src="${esc(ad.url)}" controls autoplay muted></video>` : `<img src="${esc(ad.url)}" alt="">`}</div>`); mm.classList.add('shbigmodal'); mm.addEventListener('click', () => mm.remove()); };
  }
  function renderGal(box) {
    const gal = box.querySelector('#sh_gal');
    gal.innerHTML = SH.items.slice(0, 40).map((it) => {
      const n = SH.sel.indexOf(it.rel);
      const media = it.video ? `<video src="${srcOf(it)}" muted preload="metadata"></video><i class="pl">▶</i>` : `<img src="${srcOf(it)}" alt="" loading="lazy">`;
      return `<button class="shg${n >= 0 ? ' on' : ''}" data-rel="${esc(it.rel)}" title="${esc(it.name)}">${media}${n >= 0 ? `<b class="nr">${n + 1}</b>` : ''}${it.store ? `<em>${t('Store-Bild')}</em>` : ''}</button>`;
    }).join('') || `<p class="muted">${t('Noch keine eigenen Screenshots.')}</p>`;
    const n = box.querySelector('#sh_n'); if (n) n.textContent = SH.sel.length ? '· ' + t('{0} gewählt', SH.sel.length) : '';
  }
  function bigView(it) {
    const m = modal(`<div class="shbig">${it.video ? `<video src="${srcOf(it)}" controls autoplay muted></video>` : `<img src="${srcOf(it)}" alt="">`}</div>`);
    m.classList.add('shbigmodal'); m.addEventListener('click', () => m.remove());
  }
  const loadImg = (src) => new Promise((res) => { const i = new Image(); i.crossOrigin = 'anonymous'; i.onload = () => res(i); i.onerror = () => res(null); i.src = src; });
  function rr(g, x, y, w, h, r) { g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r); g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath(); }
  function wrap(g, txt, w, max) { const out = []; let cur = ''; for (const word of txt.split(' ')) { const n = cur ? cur + ' ' + word : word; if (g.measureText(n).width <= w) cur = n; else { if (cur) out.push(cur); cur = word; } } if (cur) out.push(cur); return out.slice(0, max); }
  let drawSeq = 0;
  async function drawCard(box) {
    const cv = box.querySelector('#sh_cv'); if (!cv) return; const my = ++drawSeq;
    if (SH.card === 'none') { cv.hidden = true; return; } cv.hidden = false;
    const story = SH.card === 'story', feat = SH.card === 'feature' ? FEATURES.find((f) => f[0] === SH.feat) : null;
    const W = 1080, H = story ? 1920 : 1350; cv.width = W; cv.height = H; const g = cv.getContext('2d');
    const cs = getComputedStyle(document.documentElement); const acc = cs.getPropertyValue('--acc').trim() || '#FFFC00'; const bg = cs.getPropertyValue('--bg').trim() || '#0F0F10'; const fg = cs.getPropertyValue('--fg').trim() || '#ffffff';
    const style = S.settings.cardStyle || 'std', Q = window.SCQuest, ri = Q ? Q.rankIndex(Qs().xp) : 0;
    g.fillStyle = bg; g.fillRect(0, 0, W, H);
    const grd = g.createLinearGradient(0, 0, W, H); grd.addColorStop(0, acc + '55'); grd.addColorStop(1, 'transparent'); g.fillStyle = grd; g.fillRect(0, 0, W, H);
    if (style === 'neon') { const n = g.createLinearGradient(0, H, W, 0); n.addColorStop(0, '#00E5FF55'); n.addColorStop(1, '#FF2BD655'); g.fillStyle = n; g.fillRect(0, 0, W, H); }
    const top = story ? 260 : 70;
    const ic = await loadImg('icon.png'); if (my !== drawSeq) return; if (ic) { g.save(); rr(g, 80, top, 150, 150, 36); g.clip(); g.drawImage(ic, 80, top, 150, 150); g.restore(); }
    g.fillStyle = fg; g.font = '800 76px Poppins, "Segoe UI", sans-serif'; g.fillText('Snap Chronik', 260, top + 80);
    g.fillStyle = acc; { const sl = t('Deine Fotos als Zeitreise, lokal und privat.'); let fs = 40; do { g.font = `600 ${fs}px Poppins, "Segoe UI", sans-serif`; fs -= 2; } while (fs > 22 && g.measureText(sl).width > W - 262 - 60); g.fillText(sl, 262, top + 135); }
    let extra = 0;
    if (feat) {
      const title = feat[1] + ' ' + t(feat[2]); let fs = 64; do { g.font = `800 ${fs}px Poppins, "Segoe UI", sans-serif`; fs -= 2; } while (fs > 40 && g.measureText(title).width > W - 160);
      g.fillStyle = fg; g.fillText(title, 80, top + 250);
      g.font = '500 40px Poppins, "Segoe UI", sans-serif'; g.fillStyle = fg + 'cc'; const lines = wrap(g, t(feat[3]), W - 160, 2); lines.forEach((l, i) => g.fillText(l, 80, top + 310 + i * 52));
      extra = 140 + lines.length * 52;
    }
    const sel = feat ? (feat[4] ? { rel: feat[4], store: true } : null) : (SH.items.find((x) => SH.sel.includes(x.rel) && !x.video) || SH.items.find((x) => x.store));
    const sh = sel ? await loadImg(srcOf(sel)) : null; if (my !== drawSeq) return;
    const land = sh && sh.width > sh.height;
    // Hochformat-Bild im Handy-Rahmen, Querformat (PC-Screenshot) im Bildschirm-Rahmen
    let phW, phH, px, py = top + 220 + extra, rad = 48;
    if (land) { phW = 920; phH = Math.round(phW * sh.height / sh.width); px = (W - phW) / 2; rad = 18; if (story) py = top + 300 + extra; }
    else { phH = (story ? 960 : 860) - (story ? extra * 0.5 : extra); phW = Math.round(phH * 0.56); px = (W - phW) / 2 - (story ? 0 : 140); }
    if (!sh && feat) { g.font = '320px "Segoe UI Emoji", sans-serif'; g.textAlign = 'center'; g.fillText(feat[1], W / 2 - (story ? 0 : 140), py + phH / 2 + 110); g.textAlign = 'left'; }
    else {
      g.save(); g.shadowColor = 'rgba(0,0,0,.45)'; g.shadowBlur = 50; g.fillStyle = '#111'; rr(g, px - 18, py - 18, phW + 36, phH + 36, rad + 16); g.fill(); g.restore();
      g.save(); rr(g, px, py, phW, phH, rad); g.clip(); g.fillStyle = '#000'; g.fillRect(px, py, phW, phH);
      if (sh) { const s = Math.max(phW / sh.width, phH / sh.height); const w = sh.width * s, h = sh.height * s; g.drawImage(sh, px + (phW - w) / 2, py + (phH - h) / 2, w, h); }
      g.restore();
      if (land) { g.fillStyle = '#111'; g.fillRect(W / 2 - 90, py + phH + 18, 180, 40); g.fillRect(W / 2 - 160, py + phH + 56, 320, 14); }
    }
    // QR zum gewählten Store-Link
    const link = withUtm(LINKS[SH.link], 'card');
    try {
      const q = qrcode(0, 'M'); q.addData(link); q.make(); const n = q.getModuleCount(); const size = 280; const cell = Math.floor(size / (n + 8)); const qs = cell * (n + 8);
      const qx = story || land ? (W - qs) / 2 : W - qs - 80, qy = story ? H - qs - 150 : land ? Math.min(H - qs - 130, py + phH + 160) : py + phH - qs;
      g.fillStyle = '#fff'; rr(g, qx, qy, qs, qs, 24); g.fill(); g.fillStyle = '#000';
      for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (q.isDark(r, c)) g.fillRect(qx + (c + 4) * cell, qy + (r + 4) * cell, cell, cell);
      g.fillStyle = fg; g.font = '600 34px Poppins, "Segoe UI", sans-serif'; g.textAlign = 'center';
      g.fillText({ play: 'Google Play', ms: 'Microsoft Store', flondy: 'Flondy Store' }[SH.link], qx + qs / 2, qy - 20); g.textAlign = 'left';
    } catch { /* */ }
    g.fillStyle = fg + 'aa'; g.font = '500 30px Poppins, "Segoe UI", sans-serif'; g.fillText('Flondy Dev.', 80, H - 60);
    if (Q && ri > 0) { const b = Q.RANKS[ri][1] + ' ' + t(Q.RANKS[ri][0]); g.font = '700 30px Poppins, "Segoe UI", sans-serif'; const w = g.measureText(b).width; g.fillStyle = acc + '66'; rr(g, W - 80 - w - 24, H - 100, w + 48, 52, 26); g.fill(); g.fillStyle = fg; g.textAlign = 'right'; g.fillText(b, W - 68, H - 63); g.textAlign = 'left'; }
    const border = { gold: ['#FFD54F', '#B8860B'], neon: ['#00E5FF', '#FF2BD6'], legend: ['#FFF176', '#FF8F00'] }[style];
    if (border) { const bg2 = g.createLinearGradient(0, 0, W, H); bg2.addColorStop(0, border[0]); bg2.addColorStop(1, border[1]); g.strokeStyle = bg2; g.lineWidth = 20; rr(g, 14, 14, W - 28, H - 28, 40); g.stroke(); }
    if (style === 'legend') { g.font = '90px "Segoe UI Emoji", sans-serif'; g.textAlign = 'center'; g.fillText('👑', W - 110, story ? 200 : 140); g.textAlign = 'left'; }
  }
  async function doTarget(k, box, m) {
    const msg = box.querySelector('#sh_txt').value.trim(); const link = withUtm(LINKS[SH.link], k);
    const msgT = msg.replace(withUtm(LINKS[SH.link], 'text'), link);
    let card = null;
    if (SH.card !== 'none' && ['wa', 'tg', 'mail', 'img', 'fb', 'x', 'threads'].includes(k)) { try { card = await CAP.saveCard(box.querySelector('#sh_cv').toDataURL('image/png')); } catch { /* */ } }
    const imgHint = card && card.ok ? t('Die Teilen-Karte ist in der Zwischenablage, mit Strg+V anhängen.') : '';
    if (k === 'wa') A.openLink('https://wa.me/?text=' + encodeURIComponent(msgT));
    else if (k === 'tg') A.openLink('https://t.me/share/url?url=' + encodeURIComponent(link) + '&text=' + encodeURIComponent(msgT.replace(link, '').trim()));
    else if (k === 'fb') { await CAP.copyText(msgT); A.openLink('https://www.facebook.com/sharer/sharer.php?u=' + encodeURIComponent(link)); }
    else if (k === 'x') A.openLink('https://twitter.com/intent/tweet?text=' + encodeURIComponent(msgT));
    else if (k === 'threads') A.openLink('https://www.threads.net/intent/post?text=' + encodeURIComponent(msgT));
    else if (k === 'mail') A.openLink('mailto:?subject=' + encodeURIComponent('Snap Chronik') + '&body=' + encodeURIComponent(msgT));
    else if (k === 'copy') { await (CAP ? CAP.copyText(msgT) : A.clipWrite(msgT)); toast('📋 ' + t('Text mit Link kopiert')); }
    else if (k === 'qr') return showQr(link);
    else if (k === 'img') { if (card && card.ok) toast('🖼️ ' + t('Teilen-Karte kopiert, mit Strg+V einfügen.')); else if (SH.sel[0] && !SH.sel[0].startsWith('share/')) { await CAP.copyImage(SH.sel[0]); toast('🖼️ ' + t('Bild kopiert, mit Strg+V einfügen.')); } else return toast(t('Wähle zuerst ein eigenes Bild oder eine Teilen-Karte.')); }
    else if (k === 'folder') { const own = SH.sel.find((r) => !r.startsWith('share/')); if (own) CAP.show(own); else openDir(); }
    if (imgHint && ['wa', 'tg', 'mail', 'fb', 'x', 'threads'].includes(k)) toast('🖼️ ' + imgHint);
    if (k !== 'folder') {
      thanks(m);
      const flags = []; if (SH.link === 'ms') flags.push('ms'); if (SH.sel.some((r) => !r.startsWith('share/'))) flags.push('own'); if (SH.card === 'story' && card && card.ok) flags.push('storycard'); if (SH.card === 'feature' && card && card.ok) flags.push('feature');
      if (window.SCQuestUI) setTimeout(() => SCQuestUI.act(k === 'img' ? 'card' : 'share', k, flags), 900);
    }
  }
  function showQr(link) {
    let svg = ''; try { const q = qrcode(0, 'M'); q.addData(link); q.make(); svg = q.createSvgTag(7, 4); } catch { /* */ }
    modal(`<h3>▦ ${t('QR-Code')}</h3><div class="shqr">${svg}</div><p class="muted" style="word-break:break-all">${esc(link)}</p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Schließen')}</button></div>`);
  }
  function thanks(m) {
    const d = document.createElement('div'); d.className = 'shthanks' + (reduce() ? '' : ' anim'); d.innerHTML = `<span>💛</span><b>${t('Danke fürs Teilen!')}</b>`;
    (m.querySelector('.sharebox') || document.body).appendChild(d); setTimeout(() => d.remove(), 2200);
  }

  window.SCShare = { buildBar, takeShot, openShare, openDir, startRec, stopRec, refreshCount, drawCard: () => drawCard($('.sharebox')), state: SH };
  document.addEventListener('keydown', (e) => { if (e.key === 'F12' && e.ctrlKey) { e.preventDefault(); takeShot(); } });
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', buildBar); else buildBar();
})();
