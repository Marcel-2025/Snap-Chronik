#!/usr/bin/env python3
"""Snap Chronik 1.4.0 – baut die Sprachdateien aus shared/i18n/src/<lang>_<n>.txt (eine Zeile je Schlüssel, Reihenfolge wie _keys.json)
und verteilt sie an Android (src/main/resources/i18n/<lang>.json) und Windows (renderer/lib/lang/<lang>.js).
Prüft: Anzahl Zeilen, Platzhalter {0}/{1} vollständig, keine leeren Texte.
Neue Texte: tools/i18n_extract.py laufen lassen, fehlende Zeilen ergänzen (Datei _neu_<lang>.txt) und erneut bauen."""
import json, os, re, glob, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'shared/i18n/src')
LANGS = ['es', 'fr', 'it', 'nl', 'pl', 'pt']
keys = list(json.load(open(os.path.join(ROOT, 'shared/i18n/_keys.json'), encoding='utf-8')).keys())
ok = True
# Ab 1.4.0: shared/i18n/<lang>.json ist die Quelle. Neue Texte: _keys_neu.json (Liste) + src/<lang>_neu.txt (gleiche Reihenfolge).
if os.path.exists(os.path.join(ROOT, 'shared/i18n/es.json')):
    neu = json.load(open(os.path.join(SRC, '_keys_neu.json'), encoding='utf-8')) if os.path.exists(os.path.join(SRC, '_keys_neu.json')) else []
    for l in LANGS:
        t = json.load(open(os.path.join(ROOT, 'shared/i18n', f'{l}.json'), encoding='utf-8'))
        if neu:
            add = open(os.path.join(SRC, f'{l}_neu.txt'), encoding='utf-8').read().rstrip('\n').split('\n')
            if len(add) != len(neu): print(f'{l}_neu.txt: {len(add)} Zeilen, erwartet {len(neu)}'); ok = False; continue
            for k, v in zip(neu, add): t[k] = v
        for k in keys:
            if k not in t: print(f'{l}: fehlt {k!r}'); ok = False; continue
            a = sorted(re.findall(r'\{\d\}', k)); b = sorted(re.findall(r'\{\d\}', t[k]))
            if a != b: print(f'{l}: Platzhalter {a} ≠ {b} bei {k!r}'); ok = False
        json.dump({k: t[k] for k in sorted(t) if k in keys}, open(os.path.join(ROOT, 'shared/i18n', f'{l}.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1, sort_keys=True)
    LANGS_DONE = True
else:
    LANGS_DONE = False
for l in ([] if LANGS_DONE else LANGS):
    files = sorted(glob.glob(os.path.join(SRC, f'{l}_*.txt')), key=lambda f: int(re.search(r'_(\d+)\.txt$', f).group(1)))
    lines = []
    for f in files:
        lines += open(f, encoding='utf-8').read().split('\n')[:-1] if open(f, encoding='utf-8').read().endswith('\n') else open(f, encoding='utf-8').read().split('\n')
    # bereits vorhandene Tabelle (für Schlüssel, die nach einer Neusortierung in anderen Dateien stehen)
    if len(lines) != len(keys):
        print(f'{l}: {len(lines)} Zeilen, erwartet {len(keys)}'); ok = False; continue
    table = {}
    for k, v in zip(keys, lines):
        v = v.replace('\\n', '\n')
        if not v.strip(): print(f'{l}: leer für {k!r}'); ok = False
        a = sorted(re.findall(r'\{\d\}', k)); b = sorted(re.findall(r'\{\d\}', v))
        if a != b: print(f'{l}: Platzhalter {a} ≠ {b} bei {k!r} → {v!r}'); ok = False
        if k.endswith(' ') != v.endswith(' ') and not k.endswith(': '): print(f'{l}: Leerzeichen am Ende passt nicht bei {k!r}'); ok = False
        table[k] = v
    json.dump(table, open(os.path.join(ROOT, 'shared/i18n', f'{l}.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1, sort_keys=True)
if not ok: sys.exit('Fehler – nichts verteilt')
ares = os.path.join(ROOT, 'android/app/src/main/resources/i18n'); os.makedirs(ares, exist_ok=True)
wres = os.path.join(ROOT, 'windows/renderer/lib/lang'); os.makedirs(wres, exist_ok=True)
for l in LANGS:
    t = json.load(open(os.path.join(ROOT, 'shared/i18n', f'{l}.json'), encoding='utf-8'))
    json.dump(t, open(os.path.join(ares, f'{l}.json'), 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
    open(os.path.join(wres, f'{l}.js'), 'w', encoding='utf-8').write(
        '// Automatisch erzeugt von tools/i18n_build.py – nicht von Hand ändern.\n(window.SC_I18N = window.SC_I18N || {})[' + json.dumps(l) + '] = '
        + json.dumps(t, ensure_ascii=False, separators=(',', ':')) + ';\n')
print('OK –', len(keys), 'Texte ×', len(LANGS), 'Sprachen verteilt')
