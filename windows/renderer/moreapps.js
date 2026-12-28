// 1.4.4: „Mehr Apps von Flondy Dev.“ – gut sichtbar (Seitenleiste, Kopfzeile, Einstellungen, Über).
// Zuerst alle PC Apps mit Microsoft Store Link, danach die Android Apps mit Google Play Link.
// Liste und Symbole liegen in der App (shared/flondy_apps.json, shared/apps), Stand siehe "checked" in der Datei.
(function () {
  const $ = (s, r) => (r || document).querySelector(s);
  const SELF = 'dev.flondy.snap';
  const M = { apps: null, open: false };
  const msWeb = (id) => 'https://apps.microsoft.com/detail/' + id;
  const msApp = (id) => 'ms-windows-store://pdp/?productid=' + id;
  const playUrl = (pkg) => 'https://play.google.com/store/apps/details?id=' + pkg;

  async function load() {
    if (M.apps) return M.apps;
    try { M.apps = (await (await fetch('shared/flondy_apps.json')).json()).apps.filter((a) => a.play !== SELF); } catch { M.apps = []; }
    return M.apps;
  }
  const pcApps = (l) => l.filter((a) => a.ms).sort((a, b) => a.game - b.game);
  const androidApps = (l) => l.filter((a) => !a.ms && a.play).sort((a, b) => a.game - b.game);

  function card(a, pc) {
    return `<div class="ma-card${pc ? ' pc' : ''}"><img src="shared/apps/${esc(a.icon)}" alt="" loading="lazy"><div class="ma-tx"><b>${esc(a.name)}</b>
      <small>${pc ? 'Windows · Microsoft Store' + (a.play ? ' · Android' : '') : (a.game ? t('Spiel') : 'App') + ' · Google Play'}</small>
      <div class="ma-btns">${pc ? `<button class="btn pri" data-act="mastore" data-id="${a.ms}">Microsoft Store</button>${a.play ? `<button class="btn" data-act="maplay" data-p="${esc(a.play)}">Android</button>` : ''}`
        : `<button class="btn pri" data-act="maplay" data-p="${esc(a.play)}">Google Play</button>`}</div></div></div>`;
  }
  async function open() {
    const l = await load(); const pc = pcApps(l), and = androidApps(l);
    let box = $('#morebox'); if (!box) { box = document.createElement('div'); box.id = 'morebox'; box.className = 'morebox'; document.body.appendChild(box); }
    box.innerHTML = `<div class="pv-head"><h2>✨ ${t('Mehr Apps von Flondy Dev.')}</h2><span class="sp"></span><button class="ib" data-act="maclose" title="Esc">✕</button></div>
      <div class="ma-hero"><div><h3>💻 ${t('{0} PC Apps im Microsoft Store', nf(pc.length + 1))}</h3>
        <p>${t('Alle Apps von Flondy Dev. für Windows. Ein Klick öffnet die Seite direkt im Microsoft Store.')}</p></div>
        <button class="btn" data-act="mapublisher">${t('Alle im Microsoft Store')}</button></div>
      <div class="ma-grid">${pc.map((a) => card(a, true)).join('')}</div>
      <h3 class="ma-sec">📱 ${t('Weitere Android Apps und Spiele')}</h3>
      <div class="ma-grid">${and.map((a) => card(a, false)).join('')}</div>
      <p style="margin:18px 0"><button class="btn" data-act="maplayall">${t('Alle Apps bei Google Play')}</button></p>`;
    box.classList.add('on'); M.open = true; box.scrollTop = 0;
  }
  function close() { M.open = false; const b = $('#morebox'); if (b) { b.classList.remove('on'); b.innerHTML = ''; } }
  const link = (u) => A.openLink(u);
  Object.assign(ACT, {
    moreapps: () => open(), maclose: () => close(),
    mastore: (a) => { const id = a.dataset.id; if (A.mode === 'native') link(msApp(id)); else link(msWeb(id)); },
    maplay: (a) => link(playUrl(a.dataset.p)),
    mapublisher: () => link('https://apps.microsoft.com/search/publisher?name=Flondy+Dev.'),
    maplayall: () => link('https://play.google.com/store/apps/dev?id=6892475632884505831'),
  });
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape' && M.open && !document.querySelector('.modal')) { e.stopPropagation(); close(); } }, true);
  /** Banner für Einstellungen und Über */
  window.SCMoreApps = {
    open, close, state: M,
    banner: () => `<button class="ma-banner" data-act="moreapps"><span class="ma-ico">✨</span><span><b>${t('Mehr Apps von Flondy Dev.')}</b><small>${t('Alle PC Apps im Microsoft Store und die Android Apps bei Google Play')}</small></span><span class="ma-go">›</span></button>`,
  };
})();
