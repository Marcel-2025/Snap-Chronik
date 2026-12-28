/* Snap Chronik 1.5.0 · §13 Teilen-Quest (Windows): Seite „Teilen & Belohnungen“, XP-Rückmeldung, Teilen-Hinweis nach Erfolgen,
   Bewertungsfenster nach Erfolgsmoment (Store-Version), Danke-Geschenke über Microsoft-Store-Add-ons. Gleiche Regeln wie Android. */
(function () {
  'use strict';
  const Q = window.SCQuest;
  const DAY = 86400000;
  const st = () => Q.norm(S.settings.quest);
  async function save(q) { await setSetting({ quest: q }); }
  const rk = (xp) => Q.RANKS[Q.rankIndex(xp)];
  const trialText = (h) => (h % 24 === 0 ? (h === 24 ? t('1 Tag') : t('{0} Tage', h / 24)) : t('{0} Std.', h));
  const leftText = (ms) => { const m = Math.floor(ms / 60000), h = Math.floor(m / 60), d = Math.floor(h / 24); return d > 0 ? t('{0} T {1} Std.', d, h % 24) : t('{0} Std. {1} Min.', h, m % 60); };

  /** Eine Teilen-Aktion zählen und Rückmeldung zeigen. kind: share | story | card | invite */
  async function act(kind, target, flags) {
    const q = st(); const r = Q.act(q, kind, target, flags || [], Date.now()); await save(q);
    const msg = [];
    if (r.counted && r.xp > 0) msg.push('+' + r.xp + ' XP'); else if (!r.counted) msg.push(t('Tageslimit erreicht, morgen gibt es wieder XP'));
    if (r.rankUp != null) msg.push(Q.RANKS[r.rankUp][1] + ' ' + t('Neuer Rang: {0}', t(Q.RANKS[r.rankUp][0])));
    const a = r.newAch[0] && Q.ACHIEVEMENTS.find((x) => x[0] === r.newAch[0]); if (a) msg.push(a[1] + ' ' + t(a[2]));
    if (r.trialH > 0) msg.push('👑 ' + t('{0} Premium gratis', trialText(r.trialH)));
    if (msg.length) toast(msg.join(' · '));
    if (r.rankUp != null || r.trialH > 0) confetti();
    if (r.trialH > 0) await refreshEnt();
    if ($('.questbox')) render($('.questbox'));
    return r;
  }
  async function refreshEnt() {
    try { S.store = (await A.storeState()) || S.store; S.ent = S.store.ent || S.ent; } catch { /* */ }
    if (S.info.dev) S.ent = C.entitlements(['mc_lifetime', 'mc_pack_alle']);
    applySkin(); buildChrome(); renderView();
  }

  // ---------- Seite „Teilen & Belohnungen“ ----------
  function open() {
    document.querySelectorAll('.questmodal').forEach((x) => x.remove());
    const m = modal('<div class="questbox"></div>'); m.classList.add('questmodal');
    const box = m.querySelector('.questbox'); render(box);
    const tm = setInterval(() => { if (!document.body.contains(box)) return clearInterval(tm); render(box); }, 30000);
    box.addEventListener('click', async (e) => {
      const b = e.target.closest('[data-q]'); if (!b) return;
      const k = b.dataset.q;
      if (k === 'close') return m.remove();
      if (k === 'share') { m.remove(); return window.SCShare && SCShare.openShare(); }
      if (k === 'invite') return invite();
      if (k === 'shop') { m.remove(); return showView('shop'); }
      if (k === 'style') { const s = b.dataset.s; if (!Q.styleUnlocked(s, st().xp)) return toast('🔒 ' + t('Wird mit einem höheren Rang frei')); await setSetting({ cardStyle: s }); render(box); }
    });
  }
  function render(box) {
    const q = st(), now = Date.now(), ri = Q.rankIndex(q.xp), r = Q.RANKS[ri], next = Q.RANKS[ri + 1];
    const today = q.day === Q.dayOf(now) ? q.dayCount : 0; const style = S.settings.cardStyle || 'std';
    box.innerHTML = `<div class="qhead"><h2>🏆 ${t('Teilen & Belohnungen')}</h2><button class="ib" data-q="close" aria-label="${t('Schließen')}">✕</button></div>
      <p class="muted">${t('Teile Snap Chronik mit Freunden und sammle XP, Erfolge und Belohnungen. Teilen ist freiwillig, die App funktioniert auch ohne.')}</p>
      <div class="qrank"><span class="qico">${r[1]}</span><div style="flex:1;min-width:0"><b>${esc(t(r[0]))}</b><div class="muted">${q.xp} XP${next ? ' · ' + t('noch {0} XP bis {1}', next[2] - q.xp, t(next[0])) : ''}</div>
        <div class="qbar"><i style="width:${Math.round(Q.progress(q.xp) * 100)}%"></i></div>
        <div class="row qstats"><span>🔥 ${t('Serie: {0} Tage', q.streak)}</span><span>📤 ${t('{0}× geteilt', q.shares)}</span><span>📅 ${t('Heute {0}/{1}', today, Q.MAX_PER_DAY)}</span></div>
        <div class="qranks">${Q.RANKS.map((x, i) => `<span class="${i <= ri ? 'on' : ''}" title="${esc(t(x[0]))}">${x[1]}</span>`).join('')}</div></div></div>
      <div class="qcard"><b>👑 ${t('Premium-Testzeit')}</b>
        ${Q.trialActive(q, now) ? `<p class="qacc">${t('Premium ist aktiv, noch {0}.', leftText(q.trialUntil - now))}</p>` : q.trialUntil > 0 ? `<p class="muted">${t('Deine Testzeit ist abgelaufen. Danke fürs Ausprobieren! Mit Premium bleibt alles freigeschaltet.')}</p>${premium() ? '' : `<button class="btn" data-q="shop">${t('Premium ansehen')}</button>`}` : ''}
        <small class="muted">${t('Erstes Teilen: 24 Stunden · Rang Botschafter: 3 Tage · Rang Star: 7 Tage. Höchstens 14 Tage pro Jahr, danach läuft sie einfach ab.')}</small></div>
      <div class="row" style="gap:8px;flex-wrap:wrap"><button class="btn pri" data-q="share">📤 ${t('App teilen')}</button><button class="btn" data-q="invite">💌 ${t('Freunde einladen')}</button></div>
      <h3>${t('Erfolge')} · ${q.ach.length}/${Q.ACHIEVEMENTS.length}</h3>
      <div class="qach">${Q.ACHIEVEMENTS.map((a) => { const got = q.ach.includes(a[0]); return `<div class="qa${got ? ' on' : ''}"><span>${got ? a[1] : '🔒'}</span><b>${esc(t(a[2]))}</b><small>${esc(t(a[3]))}</small></div>`; }).join('')}</div>
      <h3>${t('Belohnungen')}</h3>
      <div class="qrew">${Q.CARD_STYLES.slice(1).map(([k, n, ri2]) => { const open = ri >= ri2; return `<button class="qr${open ? '' : ' locked'}${style === k ? ' on' : ''}" data-q="style" data-s="${k}"><span>${open ? '🎨' : '🔒'}</span><div><b>${esc(t('Karten-Stil „{0}“', t(n)))}</b><small>${esc(t('ab Rang {0}', t(Q.RANKS[ri2][0])))}</small></div>${style === k ? '<i>✓</i>' : ''}</button>`; }).join('')}
        <div class="qr"><span>${r[1]}</span><div><b>${t('Rang-Abzeichen auf deinen Teilen-Karten (ab Rang Unterstützer)')}</b></div></div></div>
      <p class="muted" style="font-size:12px">${t('Regeln: höchstens 5 gezählte Teilen-Aktionen pro Tag. Teilen 20 XP, Story oder Status 30 XP, Einladung 25 XP, Teilen-Karte 10 XP, Serie +10 XP pro Tag. Es gibt nie Belohnungen für Bewertungen, Likes oder Follows. Beim belohnten Teilen steht #Werbung im Text.')}</p>`;
  }
  async function invite() {
    // Windows: kein Install-Referrer – Einladung zum Microsoft Store (zählt als Einladung, XP mit Tageslimit)
    const txt = t('Ich lade dich zu Snap Chronik ein: deine Fotos als Zeitreise, lokal und privat. {0}', 'https://apps.microsoft.com/detail/9P41QXND4DGM?utm_source=app_share&utm_medium=invite') + (S.settings.adTag === false ? '' : ' ' + t('#Werbung'));
    try { await (window.scNative && scNative.cap ? scNative.cap.copyText(txt) : A.clipWrite(txt)); } catch { /* */ }
    toast('📋 ' + t('Einladung kopiert, füge sie in einen Chat ein.'));
    await act('invite', 'invite', ['ms']);
  }

  // ---------- Erfolgsmoment: Bewertung (Vorrang, nur Store-Version) oder Teilen-Hinweis ----------
  let askedThisSession = false;
  async function successMoment(force) {
    if (askedThisSession && !force) return;
    const now = Date.now(), s = S.settings;
    const first = s.firstStart || 0, launches = s.launches || 0, last = s.reviewAsked || 0;
    const reviewDue = S.info.store && first > 0 && now - first >= 3 * DAY && launches >= 5 && (!last || now - last >= 60 * DAY);
    if (reviewDue && A.storeReview) { askedThisSession = true; await setSetting({ reviewAsked: now }); A.storeReview(); return; }
    const q = st();
    if ((s.shareHints !== false || force) && Q.hintDue(q, now)) { Q.hintShown(q, now); await save(q); askedThisSession = true; hint(); }
  }
  function hint() {
    document.querySelectorAll('.sharehint,.tipbubble').forEach((x) => x.remove());
    const h = document.createElement('div'); h.className = 'sharehint';
    h.innerHTML = `<span class="shi">🎉</span><div style="flex:1"><b>${t('Stark! Teil deinen Erfolg')}</b><p>${t('Zeig Freunden Snap Chronik und sammle XP. Für das erste Teilen gibt es 24 Stunden Premium.')}</p>
      <div class="row" style="gap:8px"><button class="btn pri" data-h="go">📤 ${t('Teilen')}</button><button class="btn" data-h="quest">🏆 ${t('Belohnungen')}</button></div></div><button class="ib" data-h="x" aria-label="${t('Schließen')}">✕</button>`;
    document.body.appendChild(h);
    h.addEventListener('click', async (e) => {
      const b = e.target.closest('[data-h]'); if (!b) return; h.remove(); const q = st();
      if (b.dataset.h === 'x') Q.hintDismissed(q, Date.now()); else q.hintDismiss = 0;
      await save(q);
      if (b.dataset.h === 'go' && window.SCShare) SCShare.openShare(); else if (b.dataset.h === 'quest') open();
    });
  }
  async function countLaunch() { const s = S.settings; await setSetting({ firstStart: s.firstStart || Date.now(), launches: (s.launches || 0) + 1 }); }

  // ---------- Danke-Geschenke (Microsoft-Store-Add-ons; ohne Store: PayPal/Patreon) ----------
  const TIP_UI = [['tip_small', '☕', 'Kleiner Kaffee', '1,99 €'], ['tip_medium', '🍰', 'Kaffee und Kuchen', '4,99 €'], ['tip_large', '🎁', 'Großes Dankeschön', '9,99 €']];
  async function tipsHtml() {
    if (!S.info.store) return '';
    let prices = {}; try { const r = await A.storeTips(); (r.products || []).forEach((p) => { prices[p.id] = p.price; }); } catch { /* */ }
    return `<div class="tipgrid">${TIP_UI.map(([id, ic, n, fb]) => `<button class="tipb" data-tip="${id}"><span>${ic}</span><b>${esc(t(n))}</b><i>${esc(prices[id] || fb)}</i></button>`).join('')}</div>`;
  }
  async function buyTip(id) {
    const r = await A.storeTip(id);
    if (r && r.ok) { confetti(); toast(t('Danke für deine Unterstützung! ☕')); } else if (r && r.msg) toast(t(r.msg));
  }

  window.SCQuestUI = { act, open, successMoment, countLaunch, hint, tipsHtml, buyTip, refreshEnt, state: st };
})();
