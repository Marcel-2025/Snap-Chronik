// 1.4.3/1.4.4: Privater Bereich (Windows). Seit 1.4.4 bleiben die Dateien unverändert im Ordner (nichts wird verschoben
// oder gelöscht). Snap Chronik blendet sie nur aus Fotos, Favoriten, Kalender, Karte und Rückblick aus und zeigt sie hier.
// Ältere, verschlüsselte Einträge aus 1.4.3 bleiben sichtbar und lassen sich zurück auf den PC holen. Optional mit PIN.
(function () {
  const N = window.scNative && window.scNative.vault;
  const $ = (s, r) => (r || document).querySelector(s);
  const P = { open: false, list: [], sel: new Set() };

  // Großansicht: Medien privater Einträge kommen über sc://vault/<id>
  const media0 = A.media.bind(A);
  A.media = (lib, it) => (it && it.vault ? 'sc://vault/' + encodeURIComponent(it.vid) : media0(lib, it));

  const toItem = (e) => ({ id: 'privat:' + e.id, vid: e.id, vault: true, rel: e.name, d: e.d || '', day: (e.d || '').slice(0, 10), dt: new Date((e.d || '').replace(' ', 'T')), t: e.t, lat: e.lat, lon: e.lon, src: 'privat' });

  async function open() {
    if (!N) return toast(t('Nur in der Windows-App'));
    const st = await N.state();
    if (st.pin && !st.unlocked) return pinDialog(t('PIN für den privaten Bereich'), async (pin) => { const r = await N.unlock(pin); if (r && r.ok) { show(); return true; } return false; });
    await N.unlock(''); show();
  }
  const mine = () => { const pv = S.priv || new Set(); return (S.index && (S.index._all || S.index.items) || []).filter((m) => pv.has(m.id)).sort((a, b) => (b.d || '').localeCompare(a.d || '')); };
  async function savePriv() {
    const all = { ...(S.settings.privItems || {}) }; all[S.lib] = [...S.priv]; await setSetting({ privItems: all });
    splitHidden(); byId = new Map((S.index._all || S.index.items).map((m) => [m.id, m])); buildChrome(); applyFilter(); if (S.view !== 'feed') renderView();
  }
  async function show(keepSel) {
    P.open = true; const st = await N.state(); let legacy = []; try { legacy = (await N.list()).map(toItem); } catch { /* keine alten Einträge */ }
    P.list = mine().concat(legacy);
    if (!keepSel) P.sel.clear(); else for (const id of [...P.sel]) if (!P.list.some((m) => m.id === id)) P.sel.delete(id);
    let box = $('#privbox'); if (!box) { box = document.createElement('div'); box.id = 'privbox'; box.className = 'privbox'; document.body.appendChild(box); }
    box.innerHTML = `<div class="pv-head"><h2>🔒 ${t('Privater Bereich')}</h2><span class="sp"></span><button class="ib" data-act="privclose" title="Esc">✕</button></div>
      <p class="muted">${t('In Snap Chronik nur hier sichtbar: nicht in Fotos, Favoriten, Kalender, Karte oder Rückblick. Die Dateien selbst bleiben unverändert in ihrem Ordner auf dem PC, es wird nichts gelöscht.')}</p>
      <div class="row"><button class="btn" data-act="privpin">🔑 ${st.pin ? t('PIN ändern oder entfernen') : t('PIN festlegen')}</button><span class="muted">${t('{0} Dateien', nf(P.list.length))}</span></div>
      ${P.list.length ? '' : `<div class="pv-empty"><b>${t('Noch leer.')}</b><br>${t('Bilder auswählen (Rechtsklick oder gedrückt halten) und „Privat“ wählen. In der Großansicht geht es über das Schloss oben.')}</div>`}
      ${P.sel.size ? `<div class="pv-selbar" id="pvsel"><button class="ib" data-act="privselclose" title="Esc">✕</button><b>${t('{0} ausgewählt', nf(P.sel.size))}</b><span class="sp"></span>
        <button class="btn" data-act="privselall">${t('Alle')}</button><button class="btn" data-act="privselrestore">🔓 ${t('Wieder in Fotos zeigen')}</button></div>`
        : (P.list.length ? `<p class="muted" style="margin:0 0 8px">${t('Rechtsklick, Strg+Klick oder gedrückt halten wählt mehrere aus')}</p>` : '')}
      <div class="pv-grid">${P.list.map((m, i) => `<button class="pv-tile${P.sel.has(m.id) ? ' on' : ''}" data-act="privitem" data-i="${i}" title="${esc(m.rel)}">${P.sel.has(m.id) ? '<span class="pv-check">✓</span>' : ''}${!m.vault
        ? `<img loading="lazy" src="${esc(A.thumb(S.lib, m))}" alt="">${m.t === 'v' ? '<span class="pv-play">▶</span>' : ''}`
        : m.t === 'v'
        ? `<video src="sc://vault/${encodeURIComponent(m.vid)}#t=0.5" preload="metadata" muted playsinline></video><span class="pv-play">▶</span>`
        : `<img loading="lazy" src="sc://vault/${encodeURIComponent(m.vid)}" alt="">`}</button>`).join('')}</div>`;
    box.classList.add('on');
  }
  async function close() {
    P.open = false; P.sel.clear(); const box = $('#privbox'); if (box) { box.classList.remove('on'); box.innerHTML = ''; }
    if ($('#lb').classList.contains('on') && lb.list[lb.i] && isPrivItem(lb.list[lb.i])) closeLb();
    await N.lock();
  }
  function pinDialog(title, check) {
    const m = modal(`<h2>${title}</h2><input type="password" id="pin" inputmode="numeric" autocomplete="off" maxlength="12" style="width:100%;font-size:20px;letter-spacing:6px">
      <p class="muted" id="pinmsg" style="min-height:18px"></p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="pinok">OK</button></div>`);
    const inp = $('#pin', m); inp.focus();
    const go = async () => { if (await check(inp.value)) m.remove(); else { $('#pinmsg', m).textContent = t('PIN stimmt nicht'); inp.select(); } };
    $('#pinok', m).onclick = go; inp.onkeydown = (e) => { if (e.key === 'Enter') go(); };
  }
  function pinSettings() {
    const m = modal(`<h2>🔑 ${t('PIN festlegen')}</h2><p class="muted">${t('Mindestens 4 Ziffern. Leer lassen und speichern entfernt die PIN.')}</p>
      <input type="password" id="p1" inputmode="numeric" maxlength="12" placeholder="${t('Neue PIN')}" style="width:100%;margin-bottom:8px"><input type="password" id="p2" inputmode="numeric" maxlength="12" placeholder="${t('PIN wiederholen')}" style="width:100%">
      <p class="muted" id="pmsg" style="min-height:18px"></p><div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="psave">${t('Speichern')}</button></div>`);
    $('#psave', m).onclick = async () => {
      const a = $('#p1', m).value.trim(), b = $('#p2', m).value.trim();
      if (a !== b) return ($('#pmsg', m).textContent = t('Die beiden Eingaben sind verschieden'));
      if (a && !/^\d{4,12}$/.test(a)) return ($('#pmsg', m).textContent = t('Mindestens 4 Ziffern'));
      await N.setPin(a || null); m.remove(); toast(a ? '🔑 ' + t('PIN gespeichert') : t('PIN entfernt')); show();
    };
  }
  /** Nachfrage, dann ausblenden. items: Einträge des aktuellen Index. Die Dateien bleiben im Ordner. */
  function ask(items) {
    items = (items || []).filter((m) => m && !isPrivItem(m)); if (!items.length) return;
    if (!N || A.mode !== 'native' || S.lib === A.DEMO_ID) return toast(t('Nur eigene Dateien auf diesem Gerät'));
    const m = modal(`<h2>🔒 ${t('In den privaten Bereich verschieben?')}</h2>
      <p>${t('{0} Dateien werden in Snap Chronik aus Fotos, Favoriten, Kalender, Karte und Rückblick ausgeblendet und sind nur noch im privaten Bereich zu sehen. Auf dem PC bleiben sie unverändert in ihrem Ordner, es wird nichts gelöscht.', nf(items.length))}</p>
      <div class="row" style="justify-content:flex-end"><button class="btn" data-act="closemodal">${t('Abbrechen')}</button><button class="btn pri" id="pgo">🔒 ${t('Verschieben')}</button></div>`);
    $('#pgo', m).onclick = async () => {
      if (!S.priv) S.priv = new Set(); const ids = items.map((x) => x.id); ids.forEach((id) => S.priv.add(id)); m.remove();
      if ($('#lb').classList.contains('on') && ids.includes((lb.list[lb.i] || {}).id)) closeLb();
      clearSel(); await savePriv();
      toast('🔒 ' + t('{0} in den privaten Bereich verschoben', nf(ids.length)) + ' · ' + t('Zu finden unter 🔒 Privat'));
    };
  }
  async function restore(ms) {
    ms = [].concat(ms); let ok = 0, back = 0;
    const own = ms.filter((m) => !m.vault); if (own.length) { own.forEach((m) => S.priv && S.priv.delete(m.id)); ok += own.length; await savePriv(); }
    for (const m of ms.filter((x) => x.vault)) { if (await N.restore(m.vid)) back++; }
    if ($('#lb').classList.contains('on')) closeLb(); P.sel.clear();
    toast(ok + back ? '✓ ' + t('Wieder in Fotos') + (ms.length > 1 ? ' · ' + nf(ok + back) : '') + (back ? ' · Bilder\\Snap Chronik' : '') : t('Wiederherstellen nicht möglich')); if (P.open) show();
  }
  const toggle = (i) => { const m = P.list[i]; if (!m) return; if (P.sel.has(m.id)) P.sel.delete(m.id); else P.sel.add(m.id); show(true); };
  const chosen = () => P.list.filter((m) => P.sel.has(m.id));
  // Rechtsklick und gedrückt halten (Touch) starten die Auswahl
  let pressT = null, pressed = false;
  document.addEventListener('contextmenu', (e) => { const tl = e.target.closest('#privbox .pv-tile'); if (!tl) return; e.preventDefault(); toggle(+tl.dataset.i); });
  document.addEventListener('pointerdown', (e) => { const tl = e.target.closest('#privbox .pv-tile'); if (!tl || e.pointerType === 'mouse') return; pressed = false; clearTimeout(pressT); pressT = setTimeout(() => { pressed = true; toggle(+tl.dataset.i); }, 500); });
  ['pointerup', 'pointercancel', 'pointermove'].forEach((ev) => document.addEventListener(ev, (e) => { if (ev !== 'pointermove' || Math.abs(e.movementX) + Math.abs(e.movementY) > 6) clearTimeout(pressT); }));

  Object.assign(ACT, {
    privopen: () => open(), privclose: () => close(), privpin: () => pinSettings(),
    privitem: (a, e) => { if (pressed) { pressed = false; return; } const i = +a.dataset.i; const m = P.list[i]; if (!m) return; if (P.sel.size || (e && (e.ctrlKey || e.metaKey))) return toggle(i); openLb(P.list, m); },
    privselclose: () => { P.sel.clear(); show(true); }, privselall: () => { if (P.sel.size === P.list.length) P.sel.clear(); else P.list.forEach((m) => P.sel.add(m.id)); show(true); },
    privselrestore: () => { const l = chosen(); if (l.length) restore(l); },
    selprivate: () => ask(selItems()), lbprivate: () => ask([lb.list[lb.i]]),
    lbrestore: () => restore(lb.list[lb.i]),
  });
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape' && P.open && !$('#lb').classList.contains('on') && !document.querySelector('.modal')) { e.stopPropagation(); if (P.sel.size) { P.sel.clear(); show(true); } else close(); } }, true);
  // Beim Minimieren oder Verstecken des Fensters wieder sperren
  document.addEventListener('visibilitychange', () => { if (document.hidden && P.open) close(); });
  window.SCPrivate = { open, close, ask, state: P };
})();
