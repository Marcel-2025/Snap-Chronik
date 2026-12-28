// 1.3.0: Video-Bedienung wie Cine Wave – für die Großansicht und den Snap-Feed.
// Maus: Klick = Play/Pause, Doppelklick = Vollbild, Rechtsklick = Menü, Mausrad über dem Video = Lautstärke.
// Touch: Tippen = Leiste ein/aus, Doppeltipp links/rechts = ∓10 s, Mitte = Bildformat, gedrückt halten = 2×,
// senkrecht wischen rechts = Lautstärke, links = Helligkeit (nicht im Feed, dort blättert senkrechtes Wischen).
(function (root) {
  const SPEEDS = [0.5, 0.75, 1, 1.25, 1.5, 2];
  const FORMATS = ['fit', 'fill', 'stretch'];
  const tx = (de, en) => (typeof window.L === 'function' ? window.L(de, en) : de);
  const fmtLabel = (f) => ({ fit: tx('Einpassen', 'Fit'), fill: tx('Füllen', 'Fill'), stretch: tx('Strecken', 'Stretch') }[f]);
  const time = (s) => { s = Math.max(0, Math.floor(s || 0)); return s >= 3600 ? `${Math.floor(s / 3600)}:${String(Math.floor(s / 60) % 60).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}` : `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`; };
  const speedLabel = (v) => Number(v).toLocaleString(typeof getLocale === 'function' ? getLocale() : 'de-DE') + '×';
  const zone = (x, w) => (w <= 0 ? 0 : x < w / 3 ? -1 : x > (w * 2) / 3 ? 1 : 0);
  const seekTarget = (start, dur, dx, w) => { if (!(w > 0)) return start; const span = dur > 0 && isFinite(dur) ? Math.min(600, dur) : 600; return Math.min(dur > 0 && isFinite(dur) ? dur : Infinity, Math.max(0, start + (dx / w) * span)); };
  const logic = { SPEEDS, FORMATS, zone, time, speedLabel, seekTarget, nextSpeed: (v) => SPEEDS[(SPEEDS.indexOf(v) + 1) % SPEEDS.length], nextFormat: (f) => FORMATS[(FORMATS.indexOf(f) + 1) % FORMATS.length], level: (start, dy, h) => Math.min(1, Math.max(0, start - dy / (h / 2))) };

  /** Hängt die Bedienung an ein <video>. opts: { host, vertical (bool), getVolume(), setVolume(v), onScreenshot(video) } */
  function attach(video, opts) {
    const host = opts.host; host.classList.add('vp'); video.controls = false; video.disablePictureInPicture = false;
    const st = { speed: 1, format: opts.format || 'fit', boost: false, bright: 1 };
    video.dataset.fmt = st.format;
    const ui = document.createElement('div'); ui.className = 'vpui';
    ui.innerHTML = `<div class="vpbub"></div><div class="vpbar"><button class="vpb vpplay" title="${tx('Play/Pause (Leertaste, K)', 'Play/Pause (Space, K)')}"></button><span class="vpt">0:00</span><input class="vpseek" type="range" min="0" max="1000" value="0"><span class="vpd">0:00</span>
      <button class="vpchip vpspeed" title="${tx('Tempo (< >)', 'Speed (< >)')}">1×</button><button class="vpchip vpfmt" title="${tx('Bildformat (A)', 'Aspect (A)')}">${fmtLabel(st.format)}</button>
      <button class="vpchip vpshot" title="${tx('Screenshot (P)', 'Screenshot (P)')}">📸</button><button class="vpchip vpfs" title="${tx('Vollbild (Doppelklick)', 'Fullscreen (double-click)')}">⛶</button></div>`;
    // 1.4.3: Touch Menü in der Mitte (10 s zurück, Abspielen/Pause, 10 s vor) – sichtbar mit der Leiste
    if (opts.touchMenu) ui.insertAdjacentHTML('afterbegin', `<div class="vpcenter"><button class="vpround vpback" title="${tx('10 Sekunden zurück (J)', '10 seconds back (J)')}"><b>↺</b><small>10</small></button><button class="vpround vpbig vpplay2" title="${tx('Play/Pause (Leertaste, K)', 'Play/Pause (Space, K)')}"></button><button class="vpround vpfwd" title="${tx('10 Sekunden vor (L)', '10 seconds forward (L)')}"><b>↻</b><small>10</small></button></div>`);
    host.appendChild(ui);
    const $ = (s) => ui.querySelector(s); const bub = $('.vpbub'); let bubT;
    const show = (s) => { bub.textContent = s; bub.classList.add('on'); clearTimeout(bubT); bubT = setTimeout(() => bub.classList.remove('on'), 900); };
    const upd = () => { host.classList.toggle('vppaused', video.paused); $('.vpplay').textContent = video.paused ? '▶' : '❚❚'; if ($('.vpplay2')) $('.vpplay2').textContent = video.paused ? '▶' : '❚❚'; $('.vpt').textContent = time(video.currentTime); $('.vpd').textContent = time(video.duration); if (!seeking && video.duration) $('.vpseek').value = Math.round((video.currentTime / video.duration) * 1000); };
    let seeking = false;
    ['timeupdate', 'play', 'pause', 'loadedmetadata', 'durationchange'].forEach((e) => video.addEventListener(e, upd));
    const toggle = () => { if (video.paused) { if (video.ended) video.currentTime = 0; video.play().catch(() => {}); } else video.pause(); upd(); };
    const jump = (d) => { if (!isFinite(video.duration)) return; video.currentTime = Math.min(video.duration, Math.max(0, video.currentTime + d)); show((d < 0 ? '« ' : '» ') + Math.abs(d) + ' s'); };
    const setSpeed = (v) => { st.speed = v; if (!st.boost) video.playbackRate = v; $('.vpspeed').textContent = speedLabel(v); show(speedLabel(v)); };
    const setFormat = (f) => { st.format = f; video.dataset.fmt = f; $('.vpfmt').textContent = fmtLabel(f); show(fmtLabel(f)); };
    const vol = (v) => { v = Math.min(1, Math.max(0, v)); opts.setVolume && opts.setVolume(v); video.volume = v; video.muted = v === 0; show('🔊 ' + Math.round(v * 100) + ' %'); };
    const bright = (v) => { st.bright = Math.min(1.6, Math.max(0.2, v)); video.style.filter = `brightness(${st.bright})`; show('☀ ' + Math.round(st.bright * 100) + ' %'); };
    const shot = () => opts.onScreenshot && opts.onScreenshot(video);
    const fs = () => { const el = host; if (document.fullscreenElement) document.exitFullscreen(); else el.requestFullscreen && el.requestFullscreen().catch(() => {}); };
    $('.vpplay').onclick = (e) => { e.stopPropagation(); toggle(); };
    let hideT = null; const wake = () => { if (!opts.touchMenu) return; host.classList.add('vpshow'); clearTimeout(hideT); hideT = setTimeout(() => { if (!video.paused) host.classList.remove('vpshow'); }, 4000); };
    if (opts.touchMenu) {
      const c = ui.querySelector('.vpcenter'); c.addEventListener('pointerdown', (e) => e.stopPropagation()); c.addEventListener('click', (e) => e.stopPropagation());
      c.addEventListener('contextmenu', (e) => { e.preventDefault(); e.stopPropagation(); video.dispatchEvent(new MouseEvent('contextmenu', { bubbles: true, clientX: e.clientX, clientY: e.clientY })); });
      $('.vpback').onclick = () => { jump(-10); wake(); }; $('.vpfwd').onclick = () => { jump(10); wake(); }; $('.vpplay2').onclick = () => { toggle(); wake(); };
      setTimeout(wake, 50); video.addEventListener('pause', () => host.classList.add('vpshow')); video.addEventListener('play', wake);
    }
    $('.vpspeed').onclick = (e) => { e.stopPropagation(); setSpeed(logic.nextSpeed(st.speed)); };
    $('.vpfmt').onclick = (e) => { e.stopPropagation(); setFormat(logic.nextFormat(st.format)); };
    $('.vpshot').onclick = (e) => { e.stopPropagation(); shot(); };
    $('.vpfs').onclick = (e) => { e.stopPropagation(); fs(); };
    const sk = $('.vpseek');
    sk.oninput = () => { seeking = true; if (video.duration) { const t = (sk.value / 1000) * video.duration; $('.vpt').textContent = time(t); show(time(t) + ' / ' + time(video.duration)); } };
    sk.onchange = () => { if (video.duration) video.currentTime = (sk.value / 1000) * video.duration; seeking = false; };
    ui.querySelector('.vpbar').addEventListener('pointerdown', (e) => e.stopPropagation());
    ui.querySelector('.vpbar').addEventListener('click', (e) => e.stopPropagation());

    // Zeiger: Maus und Touch getrennt
    let down = null, lastTap = 0, tapT = null, pressT = null;
    video.addEventListener('pointerdown', (e) => {
      if (e.button > 0) return;
      down = { x: e.clientX, y: e.clientY, t: Date.now(), type: e.pointerType, moved: false, mode: null, start: 0 };
      clearTimeout(pressT); pressT = setTimeout(() => { if (down && !down.moved) { st.boost = true; video.playbackRate = 2; show('2× ▸▸'); } }, 500);
    });
    video.addEventListener('pointermove', (e) => {
      if (!down) return; const dx = e.clientX - down.x, dy = e.clientY - down.y;
      if (!down.moved && Math.hypot(dx, dy) > 12) { down.moved = true; clearTimeout(pressT); }
      if (down.type !== 'mouse' && opts.vertical !== false && down.moved && !down.mode && Math.abs(dy) > Math.abs(dx) * 1.3) {
        const r = video.getBoundingClientRect(); down.mode = down.x - r.left > r.width / 2 ? 'vol' : 'bright'; down.start = down.mode === 'vol' ? (video.muted ? 0 : video.volume) : st.bright;
      }
      // 1.4.3: waagerecht wischen spult (Touch); volle Breite ≈ 10 Minuten, bei kurzen Videos die ganze Länge
      if (down.type !== 'mouse' && opts.seekSwipe && down.moved && !down.mode && Math.abs(dx) > Math.abs(dy) * 1.3) { down.mode = 'seek'; down.start = video.currentTime; }
      if (down.mode === 'seek') { e.preventDefault(); const w = video.getBoundingClientRect().width; down.to = logic.seekTarget(down.start, video.duration, dx, w); show(time(down.to) + ' / ' + time(video.duration)); return; }
      if (down.mode) { e.preventDefault(); const h = video.getBoundingClientRect().height; if (down.mode === 'vol') vol(logic.level(down.start, dy, h)); else bright(logic.level(down.start, dy, h)); }
    });
    const end = (e) => {
      clearTimeout(pressT); if (!down) return; const d = down; down = null;
      if (st.boost) { st.boost = false; video.playbackRate = st.speed; return; }
      if (d.mode === 'seek' && d.to != null) { video.currentTime = d.to; wake(); return; }
      if (d.moved) return;
      if (d.type === 'mouse') return; // Maus: Klick/Doppelklick unten
      const now = Date.now(); const r = video.getBoundingClientRect();
      if (now - lastTap < 300) { clearTimeout(tapT); lastTap = 0; const z = zone(e.clientX - r.left, r.width); if (z) jump(z * 10); else setFormat(logic.nextFormat(st.format)); }
      else { lastTap = now; tapT = setTimeout(() => { host.classList.toggle('vpshow'); if (host.classList.contains('vpshow')) wake(); }, 300); }
    };
    video.addEventListener('pointerup', end); video.addEventListener('pointercancel', () => { clearTimeout(pressT); if (st.boost) { st.boost = false; video.playbackRate = st.speed; } down = null; });
    video.addEventListener('click', (e) => { if (e.pointerType && e.pointerType !== 'mouse') return; e.stopPropagation(); clearTimeout(tapT); tapT = setTimeout(toggle, 220); });
    video.addEventListener('dblclick', (e) => { clearTimeout(tapT); e.stopPropagation(); const r = video.getBoundingClientRect(); const z = zone(e.clientX - r.left, r.width); if (z) jump(z * 10); else fs(); });
    video.addEventListener('wheel', (e) => { if (Math.abs(e.deltaY) <= Math.abs(e.deltaX) || opts.wheelVolume === false) return; e.preventDefault(); e.stopPropagation(); vol((video.muted ? 0 : video.volume) - Math.sign(e.deltaY) * 0.05); }, { passive: false });
    video.addEventListener('contextmenu', (e) => {
      e.preventDefault(); e.stopPropagation(); document.querySelectorAll('.vpmenu').forEach((m) => m.remove());
      const m = document.createElement('div'); m.className = 'menu vpmenu';
      const items = [[video.paused ? tx('▶ Abspielen', '▶ Play') : tx('❚❚ Pause', '❚❚ Pause'), toggle], [tx('« 10 s zurück', '« Back 10 s'), () => jump(-10)], [tx('» 10 s vor', '» Forward 10 s'), () => jump(10)], [tx('↺ Von vorn', '↺ From the start'), () => { video.currentTime = 0; }]]
        .concat(SPEEDS.map((v) => [(v === st.speed ? '✓ ' : '   ') + tx('Tempo ', 'Speed ') + speedLabel(v), () => setSpeed(v)]))
        .concat(FORMATS.map((f) => [(f === st.format ? '✓ ' : '   ') + fmtLabel(f), () => setFormat(f)]))
        .concat([['📸 Screenshot', shot], ['⛶ ' + tx('Vollbild', 'Fullscreen'), fs]]);
      m.innerHTML = items.map((x, i) => `<button data-i="${i}">${x[0]}</button>`).join('');
      document.body.appendChild(m); m.style.left = Math.min(innerWidth - 230, e.clientX) + 'px'; m.style.top = Math.min(innerHeight - m.offsetHeight - 8, e.clientY) + 'px';
      m.onclick = (ev) => { const b = ev.target.closest('button'); if (b) { items[+b.dataset.i][1](); m.remove(); } };
      setTimeout(() => document.addEventListener('click', function c(ev) { if (!m.contains(ev.target)) { m.remove(); document.removeEventListener('click', c); } }), 0);
    });
    upd();
    /** Tastatur – liefert true, wenn die Taste verarbeitet wurde. */
    const key = (e) => {
      const k = e.key;
      if (k === ' ' || k === 'k' || k === 'K') { toggle(); return true; }
      if (e.shiftKey && (k === 'ArrowLeft' || k === 'ArrowRight')) { jump(k === 'ArrowLeft' ? -5 : 5); return true; }
      if (k === 'j' || k === 'J' || k === 'l' || k === 'L') { jump(/j/i.test(k) ? -10 : 10); return true; }
      if (k === 'ArrowUp' || k === 'ArrowDown') { vol((video.muted ? 0 : video.volume) + (k === 'ArrowUp' ? 0.05 : -0.05)); return true; }
      if (k === '<' || k === '>' || k === ',' || k === '.') { const i = SPEEDS.indexOf(st.speed) + (k === '>' || k === '.' ? 1 : -1); setSpeed(SPEEDS[Math.min(SPEEDS.length - 1, Math.max(0, i))]); return true; }
      if (k === 'a' || k === 'A') { setFormat(logic.nextFormat(st.format)); return true; }
      if (k === 'p' || k === 'P') { shot(); return true; }
      if (k === 'Enter') { fs(); return true; }
      return false;
    };
    return { key, toggle, jump, setSpeed, setFormat, state: st, wake };
  }
  root.SCVideo = { attach, logic };
  if (typeof module === 'object' && module.exports) module.exports = { logic };
})(typeof window !== 'undefined' ? window : globalThis);
