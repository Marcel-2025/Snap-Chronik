// 1.5.0: „Was kann Snap Chronik?“, interaktive Tipps, Speicherplatz und „An diesem Tag“ – gleiche Liste und Regeln wie Android core/Guide.kt.
(function (root) {
  const ENTRIES = [
    [
    "feed",
    "🗓️",
    "Zeitreise nach Tagen",
    "Alle Fotos und Videos nach Tagen, mit Filtern für Fotos, Videos, Hochformat und Querformat.",
    "Tipp: Mit Kompakt siehst du viel mehr auf einmal. Die Zeitleiste kannst du oben ausschalten.",
    "feed"
    ],
    [
    "onthisday",
    "🎂",
    "An diesem Tag",
    "Oben im Feed erscheint, was du heute vor einem oder mehreren Jahren erlebt hast.",
    "Tipp: Tippe auf die Karte „An diesem Tag“, um alle Bilder von damals als Diashow zu sehen.",
    "feed"
    ],
    [
    "favs",
    "❤️",
    "Favoriten",
    "Deine Lieblingsbilder an einem Ort.",
    "Tipp: In der Großansicht genügt ein Tipp auf das Herz.",
    "favs"
    ],
    [
    "cal",
    "📅",
    "Kalender",
    "Jeder Tag mit Vorschaubild, dazu Damals und heute aus allen Jahren.",
    "Tipp: Tippe auf einen Tag, um nur die Bilder dieses Tages zu sehen.",
    "cal"
    ],
    [
    "back",
    "🎬",
    "Rückblick",
    "An diesem Tag, aktivste Tage und dein Jahresrückblick als Story.",
    "Tipp: Der Jahresrückblick läuft wie eine Story, rechts antippen geht weiter.",
    "back"
    ],
    [
    "chron",
    "📚",
    "Chronik",
    "Alle Jahre auf einen Blick mit Monatsbalken.",
    "Tipp: Ein Monatsbalken springt direkt zu diesem Monat im Feed.",
    "chron"
    ],
    [
    "map",
    "🗺️",
    "Karte",
    "Alle Fotos mit Ort auf der Karte, Ortsnamen auch offline.",
    "Tipp: Ein Punkt auf der Karte zeigt alle Bilder von diesem Ort.",
    "map"
    ],
    [
    "albums",
    "🖼️",
    "Alben",
    "Eigene Alben und Alben aus deinen Ordnern.",
    "Tipp: Halte ein Bild gedrückt, wähle mehrere aus und lege daraus ein Album an.",
    "albums"
    ],
    [
    "check",
    "🔎",
    "Datum prüfen",
    "Findet Bilder ohne Datum oder mit falschem Datum und repariert es.",
    "Tipp: Repariere das Datum, damit die Bilder auch in anderen Apps richtig sortiert sind.",
    "check"
    ],
    [
    "storage",
    "💾",
    "Speicherplatz",
    "Zeigt, wie viel Platz deine Fotos und Videos belegen, und die größten Dateien.",
    "Tipp: Große Videos findest du hier am schnellsten, wenn du Platz brauchst.",
    "storage"
    ],
    [
    "trash",
    "🗑️",
    "Papierkorb",
    "Gelöschte Bilder und Videos landen erst im Papierkorb und lassen sich wiederherstellen.",
    "Tipp: Erst wenn du den Papierkorb leerst, werden die Dateien wirklich gelöscht.",
    "trash"
    ],
    [
    "private",
    "🔒",
    "Privater Bereich",
    "Bilder aus allen Ansichten ausblenden, geschützt mit PIN.",
    "Tipp: Die Originale bleiben in der Galerie, sie werden nur in Snap Chronik ausgeblendet.",
    "private"
    ],
    [
    "reels",
    "▶️",
    "Snap-Feed",
    "Deine Fotos und Videos im Vollbild zum Durchwischen.",
    "Tipp: Nach oben wischen zeigt die nächste Erinnerung.",
    "reels"
    ],
    [
    "frame",
    "🖼️",
    "Bilderrahmen",
    "Dein Gerät wird zum digitalen Bilderrahmen mit Uhr.",
    "Tipp: Ideal für ein altes Tablet am Ladekabel.",
    "frame"
    ],
    [
    "random",
    "🎲",
    "Zufällige Erinnerung",
    "Zeigt dir ein zufälliges Bild aus all deinen Jahren.",
    "Tipp: Perfekt, wenn du nicht weißt, wo du anfangen sollst.",
    "random"
    ],
    [
    "share",
    "📤",
    "Teilen und Belohnungen",
    "Teile die App mit Karten und fertiger Werbung und sammle XP und Premium-Testzeit.",
    "Tipp: Für das erste Teilen gibt es 24 Stunden Premium.",
    "share"
    ]
    ];
  const tipFor = (view, seen) => (seen.includes('tip_' + view) ? null : ENTRIES.find((e) => e[5] === view) || null);
  const tried = (seen) => ENTRIES.filter((e) => seen.includes('used_' + e[5]) || seen.includes('used_' + e[0])).length;
  function storage(items, top = 60) {
    const p = items.filter((m) => m.t !== 'v'), v = items.filter((m) => m.t === 'v'), sum = (l) => l.reduce((a, m) => a + (m.size || 0), 0);
    const by = {}; for (const m of items) { const y = String(m.d || '').slice(0, 4); by[y] = (by[y] || 0) + (m.size || 0); }
    return { total: sum(items), photos: sum(p), videos: sum(v), nPhotos: p.length, nVideos: v.length,
      byYear: Object.entries(by).sort((a, b) => (a[0] < b[0] ? 1 : -1)), largest: items.filter((m) => m.size > 0).sort((a, b) => b.size - a.size).slice(0, top) };
  }
  function onThisDay(items, today) { const md = today.slice(5, 10), y = today.slice(0, 4); return items.filter((m) => m.d && m.d.length >= 10 && m.d.slice(5, 10) === md && m.d.slice(0, 4) < y).sort((a, b) => (a.d < b.d ? 1 : -1)); }
  function fmtSize(b, comma = true) {
    const [v, u] = b >= 1e9 ? [b / 1e9, 'GB'] : b >= 1e6 ? [b / 1e6, 'MB'] : b >= 1e3 ? [b / 1e3, 'KB'] : [b, 'B'];
    const s = v >= 100 || u === 'B' ? v.toFixed(0) : v.toFixed(1); return (comma ? s.replace('.', ',') : s) + ' ' + u;
  }
  const api = { ENTRIES, tipFor, tried, storage, onThisDay, fmtSize };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.SCGuide = api;
})(typeof window !== 'undefined' ? window : globalThis);
