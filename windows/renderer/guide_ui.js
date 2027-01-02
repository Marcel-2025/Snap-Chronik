/* Snap Chronik 1.5.0 (Windows): „Was kann Snap Chronik?“, interaktive Tipps beim ersten Besuch, „An diesem Tag“ oben im Feed, Speicherplatz.
   Gleiche Inhalte und Regeln wie Android (core/Guide.kt, ui/screens/Guide.kt). */
(function () {
  'use strict';
  const G = window.SCGuide;
  const seen = () => (Array.isArray(S.settings.guideSeen) ? S.settings.guideSeen : []);
  const tipsOn = () => S.settings.tipsOn !== false;
  async function addSeen(k) { const s = seen(); if (s.includes(k)) return; await setSetting({ guideSeen: s.concat(k) }); }
  const markUsed = (target) => addSeen('used_' + target);
  const items = () => (S.index && S.index.items) || [];
  const today = () => { const d = new Date(), z = (n) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`; };

  function go(target) {
    document.querySelectorAll('.guidemodal').forEach((x) => x.remove()); markUsed(target);
    const A2 = { share: () => window.SCShare && SCShare.openShare(), private: () => ACT.privopen && ACT.privopen(), quest: () => window.SCQuestUI && SCQuestUI.open(),
      reels: () => ACT.reels && ACT.reels(), frame: () => ACT.frame && ACT.frame(), random: () => ACT.random && ACT.random(), storage: () => storage(), trash: () => ACT.trash && ACT.trash() };
    if (A2[target]) A2[target](); else showView(target);
  }

  // ---------- Seite „Was kann Snap Chronik?“ ----------
  function open() {
    document.querySelectorAll('.guidemodal').forEach((x) => x.remove());
    const s = seen(), n = G.tried(s);
    const m = modal(`<div class="qhead"><h2>💡 ${t('Was kann Snap Chronik?')}</h2><button class="ib" data-g="close" aria-label="${t('Schließen')}">✕</button></div>
      <p class="muted">${t('Alle Funktionen mit Tipps und Tricks. Klicke auf „Ausprobieren“, um direkt hinzukommen.')}</p>
      <div class="qcard"><b>${t('{0} von {1} ausprobiert', n, G.ENTRIES.length)}</b><div class="qbar"><i style="width:${Math.round(n / G.ENTRIES.length * 100)}%"></i></div></div>
      <div class="glist">${G.ENTRIES.map(([k, ic, ti, tx, tip, tg]) => { const done = s.includes('used_' + tg) || s.includes('used_' + k); return `<div class="gi${done ? ' on' : ''}"><span class="gic">${ic}</span><div><b>${esc(t(ti))}</b>${done ? ` <em>✓ ${t('ausprobiert')}</em>` : ''}<p>${esc(t(tx))}</p><small>💡 ${esc(t(tip))}</small><br><button class="btn pri" data-go="${tg}">${t('Ausprobieren')} →</button></div></div>`; }).join('')}</div>
      <div class="row" style="gap:8px;margin-top:12px"><button class="btn" data-g="reset">💡 ${t('Tipps wieder zeigen')}</button><button class="btn" data-g="intro">${L('Einführung zeigen', 'Show intro')}</button></div>`);
    m.classList.add('guidemodal', 'questmodal');
    m.addEventListener('click', async (e) => {
      const b = e.target.closest('[data-go]'); if (b) return go(b.dataset.go);
      const g = e.target.closest('[data-g]'); if (!g) return;
      if (g.dataset.g === 'close') m.remove();
      if (g.dataset.g === 'reset') { await resetTips(); m.remove(); }
      if (g.dataset.g === 'intro') { m.remove(); ACT.welcome && ACT.welcome(); }
    });
  }
  async function resetTips() { await setSetting({ guideSeen: seen().filter((x) => !x.startsWith('tip_')), tipsOn: true }); toast('💡 ' + t('Tipps werden wieder gezeigt')); }

  // ---------- Interaktiver Tipp beim ersten Besuch ----------
  let tipTimer = null;
  function onView(v) {
    markUsed(v); clearTimeout(tipTimer); document.querySelectorAll('.tipbubble').forEach((x) => x.remove());
    if (!tipsOn() || A.mode !== 'native' || !S.libs || !S.libs.length) return;
    const e = G.tipFor(v, seen()); if (!e) return;
    tipTimer = setTimeout(() => {
      if (S.view !== v || document.querySelector('.modal,.sharehint,.privhint,#lb.on')) return;
      const b = document.createElement('div'); b.className = 'tipbubble';
      b.innerHTML = `<span class="shi">${e[1]}</span><div style="flex:1"><b>${esc(t(e[2]))}</b><p>${esc(t(e[4]))}</p>
        <div class="row" style="gap:8px;flex-wrap:wrap"><button class="btn pri" data-t="ok">${t('Verstanden')}</button><button class="btn" data-t="all">${t('Alle Funktionen')}</button><button class="btn ghost" data-t="off">${t('Keine Tipps mehr')}</button></div></div>`;
      document.body.appendChild(b);
      b.addEventListener('click', async (ev) => {
        const x = ev.target.closest('[data-t]'); if (!x) return; b.remove(); await addSeen('tip_' + v);
        if (x.dataset.t === 'all') open(); if (x.dataset.t === 'off') await setSetting({ tipsOn: false });
      });
    }, 800);
  }

  // ---------- „An diesem Tag“ oben im Feed ----------
  function feedCard(f) {
    if (S.settings.otdHidden === today() || S.filt.album || S.filt.ualbum || S.filt.folder || S.filt.types.size || S.filt.q || S.filt.orient || S.filt.src) return;
    const l = G.onThisDay(items(), today()); if (!l.length) return;
    const now = new Date().getFullYear(), years = [...new Set(l.map((m) => m.d.slice(0, 4)))];
    const c = document.createElement('div'); c.className = 'otd';
    c.innerHTML = `<div class="row" style="align-items:center;gap:10px"><span style="font-size:22px">🎂</span><div style="flex:1;min-width:0"><b>${t('An diesem Tag')}</b><small class="muted" style="display:block">${years.map((y) => (now - y === 1 ? t('vor 1 Jahr') : t('vor {0} Jahren', now - y))).join(' · ')} · ${t('{0} Elemente', nf(l.length))}</small></div><button class="ib" data-o="x" aria-label="${t('Schließen')}">✕</button></div>
      <div class="otdrow"></div><span class="otdgo">▶ ${t('Als Diashow ansehen')}</span>`;
    const row = c.querySelector('.otdrow'); l.slice(0, 12).forEach((m) => { const im = thumbImg(m); im.alt = ''; row.appendChild(im); });
    c.addEventListener('click', async (e) => {
      if (e.target.closest('[data-o=x]')) { e.stopPropagation(); c.remove(); await setSetting({ otdHidden: today() }); return; }
      markUsed('onthisday'); openLb(l, l[0], true);
    });
    f.prepend(c);
  }

  // ---------- Speicherplatz ----------
  function storage() {
    markUsed('storage');
    const st = G.storage(items()); let only = null;
    const m = modal(`<div class="qhead"><h2>💾 ${t('Speicherplatz')}</h2><button class="ib" data-s="close" aria-label="${t('Schließen')}">✕</button></div>
      <div class="stgrid"><div class="qcard"><small class="muted">💾 ${t('Gesamt')}</small><b>${G.fmtSize(st.total)} · ${t('{0} Elemente', nf(st.nPhotos + st.nVideos))}</b></div>
        <div class="qcard"><small class="muted">🖼️ ${t('Fotos')}</small><b>${G.fmtSize(st.photos)} · ${nf(st.nPhotos)}</b></div><div class="qcard"><small class="muted">🎬 ${t('Videos')}</small><b>${G.fmtSize(st.videos)} · ${nf(st.nVideos)}</b></div></div>
      ${st.total ? `<h3>${t('Pro Jahr')}</h3>${(() => { const max = Math.max(1, ...st.byYear.map((x) => x[1])); return st.byYear.map(([y, b]) => `<div class="styr"><span>${esc(y)}</span><div class="qbar"><i style="width:${Math.round(b / max * 100)}%"></i></div><small>${G.fmtSize(b)}</small></div>`).join(''); })()}` : ''}
      <h3>${t('Größte Dateien')}</h3><div class="row" style="gap:6px"><span class="chip on" data-o="">${t('Alle')}</span><span class="chip" data-o="p">${t('Fotos')}</span><span class="chip" data-o="v">${t('Videos')}</span></div>
      <div class="stlist"></div><p class="muted" style="font-size:12px">${t('Tipp: Ein Klick öffnet die Datei groß, ein Rechtsklick zeigt sie im Ordner. Löschen geht in der Großansicht über 🗑 oder die Entf Taste.')}</p>${window.SCTrash && SCTrash.count() ? `<button class="btn" data-act="trash" id="sttrash">🗑 ${t('Papierkorb')}: ${t('{0} Dateien', nf(SCTrash.count()))}</button>` : ''}`);
    m.classList.add('questmodal', 'storagemodal');
    const list = () => st.largest.filter((x) => only == null || (only === 'v') === (x.t === 'v'));
    const draw = () => {
      const box = m.querySelector('.stlist'); box.innerHTML = ''; const l = list();
      if (!l.length) { box.innerHTML = `<p class="muted">${t('Keine Größenangaben vorhanden. Lies die Bibliothek neu ein, dann erscheinen sie hier.')}</p>`; return; }
      l.forEach((x, i) => { const b = document.createElement('button'); b.className = 'stt'; b.dataset.i = i; b.appendChild(thumbImg(x)); b.insertAdjacentHTML('beforeend', `<em>${x.t === 'v' ? '▶ ' : ''}${G.fmtSize(x.size)}</em>`); box.appendChild(b); });
    };
    draw();
    m.addEventListener('click', (e) => {
      if (e.target.closest('[data-s=close]')) return m.remove();
      const o = e.target.closest('[data-o]'); if (o) { only = o.dataset.o || null; m.querySelectorAll('[data-o]').forEach((c) => c.classList.toggle('on', c === o)); draw(); return; }
      const b = e.target.closest('.stt'); if (b) { const l = list(); m.remove(); openLb(l, l[+b.dataset.i]); }
    });
    m.addEventListener('contextmenu', (e) => { const b = e.target.closest('.stt'); if (!b) return; e.preventDefault(); const x = list()[+b.dataset.i]; if (x && A.showFile) A.showFile(S.lib, x.rel); });
  }

  window.SCGuideUI = { open, onView, feedCard, storage, resetTips, markUsed };
})();
