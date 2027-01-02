// 1.6.0: Papierkorb (Windows). Gelöschte Dateien werden erst nur aus allen Ansichten genommen und liegen hier.
// Beim Leeren kommen die Dateien in den Windows Papierkorb (dort noch wiederherstellbar). Demo und Handy Ansicht im
// Browser entfernen sie nur aus Snap Chronik. Gespeichert in den Einstellungen: trashItems[lib] = { id: Zeitpunkt }.
(function () {
  const $ = (s, r) => (r || document).querySelector(s);
  const T = { open: false, sel: new Set() };
  const canDelete = () => A.mode === 'native' && S.lib !== A.DEMO_ID && !!A.trashDelete;
  const all = () => (S.index && (S.index._all || S.index.items)) || [];
  const list = () => { const tr = S.trash || new Map(); return all().filter((m) => tr.has(m.id)).sort((a, b) => (tr.get(b.id) || 0) - (tr.get(a.id) || 0)); };
  const count = () => (S.trash ? list().length : 0);
  const days = (m) => Math.max(0, Math.floor((Date.now() - ((S.trash && S.trash.get(m.id)) || Date.now())) / 86400000));
  const fmt = (b) => (window.SCGuide ? SCGuide.fmtSize(b) : nf(b));

  async function save() {
    const o = {}; for (const [k, v] of S.trash || new Map()) o[k] = v;
    if (S.lib !== A.DEMO_ID) { const store = { ...(S.settings.trashItems || {}) }; store[S.lib] = o; await setSetting({ trashItems: store }); }
    splitHidden(); byId = new Map(all().map((m) => [m.id, m])); buildChrome(); applyFilter(); if (S.view !== 'feed') renderView();
  }
  /** In den Papierkorb: sofort, ohne Nachfrage (lässt sich wiederherstellen). */
  async function move(items) {
    items = (items || []).filter((m) => m && !m.vault && !(S.trash && S.trash.has(m.id))); if (!items.length) return;
    if (!S.trash) S.trash = new Map(); const now = Date.now(); items.forEach((m) => S.trash.set(m.id, now));
    const ids = new Set(items.map((m) => m.id));
    if ($('#lb').classList.contains('on')) { const rest = lb.list.filter((m) => !ids.has(m.id)); if (!rest.length) closeLb(); else { lb.list = rest; lb.i = Math.min(lb.i, rest.length - 1); showLb(); } }
    clearSel(); await save();
    if (window.SCPrivate && SCPrivate.state.open) SCPrivate.open();
    toast('🗑 ' + t('{0} in den Papierkorb verschoben', nf(items.length)));
  }
  async function restore(ms) {
    ms = [].concat(ms).filter((m) => S.trash && S.trash.has(m.id)); if (!ms.length) return;
    ms.forEach((m) => { S.trash.delete(m.id); T.sel.delete(m.id); });
    if ($('#lb').classList.contains('on')) closeLb();
    await save(); toast('✓ ' + t('{0} wiederhergestellt', nf(ms.length))); if (T.open) show(true);
  }
  function ask(ms, everything) {
    if (!ms.length) return;
    const m = modal(`<h2>🗑 ${everything ? t('Papierkorb leeren?') : t('Endgültig löschen?')}</h2>
      <p>${t('{0} Dateien werden endgültig gelöscht. Das kann nicht rückgängig gemacht werden.', nf(ms.length))}</p>
      <p class="muted">${canDelete() ? t('Die Dateien kommen in den Windows Papierkorb. Dort kannst du sie noch zurückholen, bis du ihn leerst.') : t('Dateien am PC oder in der Demo werden nur aus Snap Chronik entfernt.')}</p>
      <div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn danger" id="trgo">🗑 ${t('Endgültig löschen')}</button></div>`);
    $('#trgo', m).onclick = async () => { m.remove(); await purge(ms); };
  }
  async function purge(ms) {
    let done = ms.map((m) => m.id), fail = [];
    if (canDelete()) { const r = await A.trashDelete(S.lib, done); done = (r && r.ok) || []; fail = (r && r.fail) || []; }
    const gone = new Set(done);
    if (S.index) { const a = all().filter((m) => !gone.has(m.id)); S.index._all = a; S.index.items = a; }
    if (S.favs && [...gone].some((id) => S.favs.has(id))) { gone.forEach((id) => S.favs.delete(id)); await A.setFavs(S.lib, [...S.favs]); }
    if (S.albums && S.albums.some((al) => al.items.some((id) => gone.has(id)))) { S.albums.forEach((al) => (al.items = al.items.filter((id) => !gone.has(id)))); if (typeof saveAlbums === 'function') saveAlbums(); }
    if (S.priv && [...gone].some((id) => S.priv.has(id))) { gone.forEach((id) => S.priv.delete(id)); const pi = { ...(S.settings.privItems || {}) }; pi[S.lib] = [...S.priv]; await setSetting({ privItems: pi }); }
    gone.forEach((id) => { S.trash.delete(id); T.sel.delete(id); });
    await save(); if (T.open) show(true);
    toast(fail.length ? '⚠ ' + t('{0} Dateien konnten nicht gelöscht werden', nf(fail.length)) : '✓ ' + t('{0} endgültig gelöscht', nf(done.length)));
  }
  function show(keepSel) {
    T.open = true; const L = list();
    if (!keepSel) T.sel.clear(); else for (const id of [...T.sel]) if (!L.some((m) => m.id === id)) T.sel.delete(id);
    let box = $('#trashbox'); if (!box) { box = document.createElement('div'); box.id = 'trashbox'; box.className = 'privbox'; document.body.appendChild(box); }
    const size = L.reduce((a, m) => a + (m.size || 0), 0);
    box.innerHTML = `<div class="pv-head"><h2>🗑 ${t('Papierkorb')}</h2><span class="sp"></span><button class="ib" data-act="trashclose" title="Esc">✕</button></div>
      <p class="muted">${canDelete() ? t('Gelöschte Dateien bleiben hier, bis du den Papierkorb leerst. Erst dann kommen sie in den Windows Papierkorb.') : t('Gelöschte Dateien bleiben hier, bis du den Papierkorb leerst. Dateien am PC oder in der Demo werden dabei nur aus Snap Chronik entfernt.')}</p>
      ${T.sel.size ? `<div class="pv-selbar" id="trsel"><button class="ib" data-act="trashselclose" title="Esc">✕</button><b>${t('{0} ausgewählt', nf(T.sel.size))}</b><span class="sp"></span>
          <button class="btn" data-act="trashselall">${t('Alle')}</button><button class="btn" data-act="trashselrestore">↩ ${t('Wiederherstellen')}</button><button class="btn danger" data-act="trashseldel">🗑 ${t('Endgültig löschen')}</button></div>`
        : `<div class="row"><span class="muted">${t('{0} Dateien', nf(L.length))}${size ? ' · ' + fmt(size) : ''}${L.length ? ' · ' + t('Rechtsklick, Strg+Klick oder gedrückt halten wählt mehrere aus') : ''}</span>
          ${L.length ? `<span class="sp"></span><button class="btn" data-act="trashrestoreall">↩ ${t('Alle wiederherstellen')}</button><button class="btn danger" data-act="trashempty">🗑 ${t('Papierkorb leeren')}</button>` : ''}</div>`}
      ${L.length ? '' : `<div class="pv-empty" id="trempty"><b>${t('Der Papierkorb ist leer.')}</b><br>${t('Bilder auswählen (Rechtsklick oder gedrückt halten) und „Löschen“ wählen. In der Großansicht geht es über 🗑 oben oder die Entf Taste.')}</div>`}
      <div class="pv-grid">${L.map((m, i) => `<button class="pv-tile${T.sel.has(m.id) ? ' on' : ''}" data-act="trashitem" data-i="${i}" title="${esc(m.rel)}">${T.sel.has(m.id) ? '<span class="pv-check">✓</span>' : ''}<img loading="lazy" src="${esc(A.thumb(S.lib, m))}" alt="">${m.t === 'v' ? '<span class="pv-play">▶</span>' : ''}<span class="tr-age">${days(m) ? t('vor {0} Tagen', nf(days(m))) : t('heute')}</span></button>`).join('')}</div>`;
    // Vorschaubild fehlt noch (z. B. Video): wie im Feed nachträglich erzeugen
    box.querySelectorAll('.pv-tile img').forEach((im, i) => { const fix = () => { im.onerror = () => im.remove(); if (typeof makeThumb !== 'function') return im.remove(); makeThumb(L[i]).then((u) => { if (u) im.src = u; else im.remove(); }, () => im.remove()); }; if (im.complete && !im.naturalWidth) fix(); else im.onerror = fix; });
    box.classList.add('on'); T.list = L;
  }
  function close() { T.open = false; T.sel.clear(); const box = $('#trashbox'); if (box) { box.classList.remove('on'); box.innerHTML = ''; } buildChrome(); }
  const toggle = (i) => { const m = T.list[i]; if (!m) return; if (T.sel.has(m.id)) T.sel.delete(m.id); else T.sel.add(m.id); show(true); };
  const chosen = () => T.list.filter((m) => T.sel.has(m.id));
  let pressT = null, pressed = false;
  document.addEventListener('contextmenu', (e) => { const tl = e.target.closest('#trashbox .pv-tile'); if (!tl) return; e.preventDefault(); toggle(+tl.dataset.i); });
  document.addEventListener('pointerdown', (e) => { const tl = e.target.closest('#trashbox .pv-tile'); if (!tl || e.pointerType === 'mouse') return; pressed = false; clearTimeout(pressT); pressT = setTimeout(() => { pressed = true; toggle(+tl.dataset.i); }, 500); });
  ['pointerup', 'pointercancel', 'pointermove'].forEach((ev) => document.addEventListener(ev, (e) => { if (ev !== 'pointermove' || Math.abs(e.movementX) + Math.abs(e.movementY) > 6) clearTimeout(pressT); }));

  Object.assign(ACT, {
    trash: () => { document.querySelectorAll('.modal').forEach((x) => x.remove()); if (window.SCGuideUI && SCGuideUI.markUsed) SCGuideUI.markUsed('trash'); show(); }, trashclose: () => close(),
    trashitem: (a, e) => { if (pressed) { pressed = false; return; } const i = +a.dataset.i; const m = T.list[i]; if (!m) return; if (T.sel.size || (e && (e.ctrlKey || e.metaKey))) return toggle(i); openLb(T.list, m); },
    trashselclose: () => { T.sel.clear(); show(true); }, trashselall: () => { if (T.sel.size === T.list.length) T.sel.clear(); else T.list.forEach((m) => T.sel.add(m.id)); show(true); },
    trashselrestore: () => restore(chosen()), trashseldel: () => ask(chosen(), false),
    trashrestoreall: () => restore(T.list), trashempty: () => ask(T.list, true),
    seltrash: () => move(selItems()), lbtrash: () => move([lb.list[lb.i]]), lbuntrash: () => restore(lb.list[lb.i]),
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && T.open && !$('#lb').classList.contains('on') && !document.querySelector('.modal')) { e.stopPropagation(); if (T.sel.size) { T.sel.clear(); show(true); } else close(); return; }
    if (e.key !== 'Delete' || document.querySelector('.modal') || /input|textarea|select/i.test((e.target && e.target.tagName) || '')) return;
    if ($('#lb').classList.contains('on')) { const m = lb.list[lb.i]; if (m && !m.vault) { e.preventDefault(); if (S.trash && S.trash.has(m.id)) return; move([m]); } return; }
    if (T.open && T.sel.size) { e.preventDefault(); ask(chosen(), false); return; }
    if (S.selecting && S.sel.size) { e.preventDefault(); move(selItems()); }
  }, true);
  window.SCTrash = { open: show, close, move, restore, purge, list, count, isTrash: (m) => !!(m && S.trash && S.trash.has(m.id)), state: T };
})();
