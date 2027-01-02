#!/usr/bin/env python3
"""Snap Chronik 1.4.0 – sammelt alle Oberflächentexte (Schlüssel = Deutsch, dazu Englisch) aus Android und Windows.
Ausgabe: shared/i18n/_keys.json  {deutsch: englisch}. Danach prüft i18n_check.py, ob jede Sprachdatei alle Schlüssel hat.
Aufruf: python3 tools/i18n_extract.py"""
import json, os, re, glob, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
keys = {}
missing_en = set()

def add(de, en):
    if not de or not de.strip(): return
    if de in keys and keys[de] != en and en != de: return
    keys[de] = en

def kt_unesc(x):
    return x.replace('\\"', '"').replace('\\\\', '\\').replace('\\n', '\n').replace('\\$', '$')

KSTR = r'"((?:[^"\\]|\\.)*)"'
# ---------- Android ----------
kt_files = glob.glob(os.path.join(ROOT, 'android/app/src/main/java/**/*.kt'), recursive=True)
src_i18n = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/i18n/I18n.kt'), encoding='utf-8').read()
for a, b in re.findall(KSTR + r'\s+to\s+' + KSTR, src_i18n):
    add(kt_unesc(a), kt_unesc(b))
android_en = dict(keys)
for f in kt_files:
    s = open(f, encoding='utf-8').read()
    for a, b in re.findall(r'\bloc\(\s*' + KSTR + r'\s*,\s*' + KSTR, s):
        add(kt_unesc(a), kt_unesc(b))
    for a in re.findall(r'\btr\(\s*' + KSTR, s):
        a = kt_unesc(a)
        if a not in keys: missing_en.add(('android', a)); add(a, a)
    for a, b in re.findall(r'\btr\(if \([^)]*\) ' + KSTR + r' else ' + KSTR, s):
        for x in (a, b):
            x = kt_unesc(x)
            if x not in keys: missing_en.add(('android', x)); add(x, x)
# Shop-Funktionen (FEATS: id, icon, name, desc, nameEn, descEn) und Social-Listen
shop = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/ui/screens/Shop.kt'), encoding='utf-8').read()
for row in re.findall(r'listOf\(' + KSTR + r'\s*,\s*' + KSTR + r'\s*,\s*' + KSTR + r'\s*,\s*' + KSTR + r'\s*,\s*' + KSTR + r'\s*,\s*' + KSTR + r'\)', shop):
    add(kt_unesc(row[2]), kt_unesc(row[4])); add(kt_unesc(row[3]), kt_unesc(row[5]))
soc = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/ui/screens/Social.kt'), encoding='utf-8').read()
for k, a, b in re.findall(KSTR + r'\s+to\s+\(?\s*' + KSTR + r'\s+to\s+' + KSTR, soc):
    add(kt_unesc(a), kt_unesc(b))
# 1.5.0: Teilen-Quest (Ränge, Erfolge, Karten-Stile) und wichtigste Funktionen – Texte werden zur Laufzeit übersetzt
qk = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/core/Quest.kt'), encoding='utf-8').read()
dyn = []
for row in re.findall(r'listOf\(' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR + r'\)', qk): dyn += [row[2], row[3]]
for row in re.findall(r'Triple\(' + KSTR + r',\s*' + KSTR + r',\s*\d+\)', qk): dyn.append(row[1] if row[0] in ('std', 'gold', 'neon', 'legend') else row[0])
shk = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/ui/screens/Share.kt'), encoding='utf-8').read()
gk = open(os.path.join(ROOT, 'android/app/src/main/java/dev/flondy/snapchronik/core/Guide.kt'), encoding='utf-8').read()
for row in re.findall(r'Entry\(' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR, gk): dyn += [row[2], row[3], row[4]]
for row in re.findall(r'Feature\(' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR + r',\s*' + KSTR, shk): dyn += [row[2], row[3]]
for x in dyn:
    x = kt_unesc(x)
    if x not in keys: missing_en.add(('android', x)); add(x, x)
keys.pop('', None)

# ---------- Windows ----------
from js_lits import parse_lit, find_calls
w = os.path.join(ROOT, 'windows/renderer')
i18n_js = open(os.path.join(w, 'lib/i18n.js'), encoding='utf-8').read()
body = i18n_js[i18n_js.index('const EN = {') + len('const EN = {'): i18n_js.index('};', i18n_js.index('const EN = {'))]
for de, en in re.findall(r"""('(?:[^'\\]|\\.)*'|"(?:[^"\\]|\\.)*")\s*:\s*('(?:[^'\\]|\\.)*'|"(?:[^"\\]|\\.)*")""", body):
    add(json.loads('"' + de[1:-1].replace('"', '\\"').replace("\\'", "'") + '"'), json.loads('"' + en[1:-1].replace('"', '\\"').replace("\\'", "'") + '"'))
win_en = {k: v for k, v in keys.items()}
for f in [os.path.join(w, 'app.js'), os.path.join(w, 'lib/vplayer.js'), os.path.join(w, 'share.js'), os.path.join(w, 'private.js'), os.path.join(w, 'moreapps.js'), os.path.join(w, 'quest.js'), os.path.join(w, 'guide_ui.js'), os.path.join(w, 'trash.js')]:
    s = open(f, encoding='utf-8').read()
    for name, args in find_calls(s, ('L', 'tx')):
        if len(args) >= 2 and args[0] is not None and args[1] is not None: add(args[0], args[1])
    for name, args in find_calls(s, ('t',)):
        if args and args[0] is not None and args[0] not in keys: missing_en.add(('windows', args[0])); add(args[0], args[0])
    # FEATS-Zeilen: [icon, name, desc, nameEn, descEn, id]
    i = s.find('const FEATS = [')
    if i >= 0:
        j = s.index('];', i); seg = s[i:j]
        for m in re.finditer(r"\[\s*'[^']*'\s*,", seg):
            p = m.end(); vals = []
            while len(vals) < 4:
                while seg[p] in ' ,\n': p += 1
                r = parse_lit(seg, p)
                if not r: break
                vals.append(r[3]); p = r[0]
            if len(vals) == 4: add(vals[0], vals[2]); add(vals[1], vals[3])
    i = s.find('const PEOPLE_L = {')
    if i >= 0:
        seg = s[i:s.index('};', i)]
        for de, en in re.findall(r"\[('(?:[^'\\]|\\.)*'),\s*('(?:[^'\\]|\\.)*')\]", seg):
            add(de[1:-1].replace("\\'", "'"), en[1:-1].replace("\\'", "'"))
for sk in json.load(open(os.path.join(w, 'shared/skins.json'), encoding='utf-8'))['skins']:
    if sk.get('name') and sk.get('nameEn'): add(sk['name'], sk['nameEn'])
    for kd, ke in (('desc', 'descEn'), ('tagline', 'taglineEn')):
        if sk.get(kd) and sk.get(ke): add(sk[kd], sk[ke])

# reine Zahlen/Formate/Code-Schnipsel weglassen
for k in list(keys):
    if re.fullmatch(r'[\d\s{}.,:%×+\-–/]*', k) or k in ('PRO', 'Premium', 'OK'): keys.pop(k)
out = os.path.join(ROOT, 'shared/i18n'); os.makedirs(out, exist_ok=True)
json.dump(dict(sorted(keys.items())), open(os.path.join(out, '_keys.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(len(keys), 'Schlüssel;', len(missing_en), 'ohne englische Fassung (Deutsch als Englisch genommen)')
for a, b in sorted(missing_en)[:400]: print('  ohne EN', a, '|', b[:110])
