// 1.5.0 (§13 Teilen-Quest): XP, Ränge, Erfolge und Premium-Testzeit fürs Teilen – lokal, kein Server.
// Gleiche Regeln wie Android core/Quest.kt (gemeinsame Testfälle in tests/selftest.js und QuestTest.kt).
(function (root) {
  const XP = { share: 20, story: 30, card: 10, invite: 25 }, XP_STREAK = 10, MAX_PER_DAY = 5, YEAR_CAP_H = 14 * 24, DAY = 86400000, HOUR = 3600000;
  const RANKS = [['Fan', '🙂', 0], ['Unterstützer', '🤝', 100], ['Botschafter', '📣', 300], ['Influencer', '🚀', 700], ['Star', '⭐', 1500], ['Legende', '👑', 3000]];
  const ACHIEVEMENTS = [
    ['first_share', '🎉', 'Erstes Teilen', 'Teile Snap Chronik zum ersten Mal.'],
    ['three_platforms', '🌐', 'Drei Plattformen', 'Teile auf 3 verschiedenen Plattformen.'],
    ['first_story', '📸', 'Erste Story', 'Teile eine Story (Instagram, Facebook, Snapchat …).'],
    ['wa_status', '🟢', 'WhatsApp-Status', 'Teile in deinem WhatsApp-Status.'],
    ['streak7', '🔥', '7-Tage-Serie', 'Teile an 7 Tagen hintereinander.'],
    ['streak30', '🏆', '30-Tage-Serie', 'Teile an 30 Tagen hintereinander.'],
    ['first_invite', '💌', 'Erste Einladung', 'Lade Freunde mit deinem Einladungslink ein.'],
    ['pc_shared', '💻', 'PC-Version geteilt', 'Teile den Link zur PC-Version im Microsoft Store.'],
    ['own_shot', '🖼️', 'Eigener Screenshot', 'Teile einen eigenen Screenshot.'],
    ['story_card', '📱', 'Story-Karte', 'Teile eine Teilen-Karte im Story-Format.'],
    ['feature_card', '✨', 'Funktion vorgestellt', 'Teile eine Funktions-Karte.'],
    ['all_ranks', '👑', 'Alle Ränge', 'Erreiche den Rang Legende.'],
  ];
  const CARD_STYLES = [['std', 'Standard', 0], ['gold', 'Goldrahmen', 1], ['neon', 'Neon', 3], ['legend', 'Legende', 5]];
  const STORY_TARGETS = new Set(['ig_story', 'fb_story', 'wa_status', 'snap', 'story']);
  const blank = () => ({ xp: 0, day: -1, dayCount: 0, lastShareDay: -1, streak: 0, bestStreak: 0, platforms: [], ach: [], shares: 0, trialUntil: 0, trialYear: 0, trialYearH: 0, granted: [], refCode: '', refHandled: false, hintDay: -1, hintDismiss: 0, hintPause: 0 });
  const norm = (s) => Object.assign(blank(), s || {});
  const rankIndex = (xp) => { let i = 0; RANKS.forEach((r, k) => { if (xp >= r[2]) i = k; }); return i; };
  const progress = (xp) => { const i = rankIndex(xp); if (i >= RANKS.length - 1) return 1; const a = RANKS[i][2], b = RANKS[i + 1][2]; return (xp - a) / (b - a); };
  const styleUnlocked = (st, xp) => { const s = CARD_STYLES.find((x) => x[0] === st); return !!s && s[2] <= rankIndex(xp); };
  const dayOf = (now, tz) => Math.floor((now - (tz == null ? new Date(now).getTimezoneOffset() * 60000 : -tz)) / DAY);
  const add = (arr, v) => { if (!arr.includes(v)) arr.push(v); };
  function grantTrial(s, hours, now) {
    const y = new Date(now).getFullYear(); if (s.trialYear !== y) { s.trialYear = y; s.trialYearH = 0; }
    const h = Math.min(hours, YEAR_CAP_H - s.trialYearH); if (h <= 0) return 0;
    s.trialYearH += h; s.trialUntil = Math.max(now, s.trialUntil) + h * HOUR; return h;
  }
  function act(s, kind, target, flags, now, today) {
    if (today == null) today = dayOf(now); flags = new Set(flags || []);
    if (s.day !== today) { s.day = today; s.dayCount = 0; }
    const before = rankIndex(s.xp), achBefore = s.ach.slice();
    if (kind !== 'card') { add(s.platforms, target); s.shares++; }
    const counted = s.dayCount < MAX_PER_DAY; let gain = 0;
    if (counted) {
      s.dayCount++; gain = XP[kind] || XP.share;
      if (kind !== 'card' && s.lastShareDay !== today) {
        s.streak = s.lastShareDay === today - 1 ? s.streak + 1 : 1;
        if (s.streak > 1) gain += XP_STREAK;
        s.bestStreak = Math.max(s.bestStreak, s.streak); s.lastShareDay = today;
      }
      s.xp += gain;
    }
    const real = kind !== 'card';
    if (real) add(s.ach, 'first_share');
    if (s.platforms.filter((p) => p !== 'copy' && p !== 'qr').length >= 3) add(s.ach, 'three_platforms');
    if (kind === 'story' || STORY_TARGETS.has(target)) add(s.ach, 'first_story');
    if (target === 'wa_status') add(s.ach, 'wa_status');
    if (s.streak >= 7) add(s.ach, 'streak7'); if (s.streak >= 30) add(s.ach, 'streak30');
    if (kind === 'invite') add(s.ach, 'first_invite');
    if (real && flags.has('ms')) add(s.ach, 'pc_shared');
    if (real && flags.has('own')) add(s.ach, 'own_shot');
    if (real && flags.has('storycard')) add(s.ach, 'story_card');
    if (real && flags.has('feature')) add(s.ach, 'feature_card');
    const after = rankIndex(s.xp); if (after === RANKS.length - 1) add(s.ach, 'all_ranks');
    let trialH = 0;
    if (real && !s.granted.includes('first')) { s.granted.push('first'); trialH += grantTrial(s, 24, now); }
    if (after >= 2 && !s.granted.includes('rank3')) { s.granted.push('rank3'); trialH += grantTrial(s, 72, now); }
    if (after >= 4 && !s.granted.includes('rank5')) { s.granted.push('rank5'); trialH += grantTrial(s, 168, now); }
    return { xp: gain, counted, newAch: s.ach.filter((a) => !achBefore.includes(a)), rankUp: after > before ? after : null, trialH };
  }
  const trialActive = (s, now) => (s.trialUntil || 0) > now;
  const hintDue = (s, now, today) => s.hintDay !== (today == null ? dayOf(now) : today) && now >= (s.hintPause || 0);
  const hintShown = (s, now, today) => { s.hintDay = today == null ? dayOf(now) : today; };
  const hintDismissed = (s, now) => { s.hintDismiss = (s.hintDismiss || 0) + 1; if (s.hintDismiss >= 3) { s.hintDismiss = 0; s.hintPause = now + 7 * DAY; } };
  const api = { XP, XP_STREAK, MAX_PER_DAY, YEAR_CAP_H, RANKS, ACHIEVEMENTS, CARD_STYLES, blank, norm, rankIndex, progress, styleUnlocked, dayOf, act, grantTrial, trialActive, hintDue, hintShown, hintDismissed };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.SCQuest = api;
})(typeof window !== 'undefined' ? window : globalThis);
