"""Kleine Hilfen zum Lesen von JS-String-Literalen und Aufrufen wie L(`…`, `…`) / t('…')."""
import json, re

def _unesc(raw):
    out = []; i = 0
    while i < len(raw):
        c = raw[i]
        if c == '\\' and i + 1 < len(raw):
            n = raw[i + 1]
            m = {'n': '\n', 't': '\t', '\\': '\\', "'": "'", '"': '"', '`': '`', '$': '$'}
            if n in m: out.append(m[n]); i += 2; continue
            if n == 'u': out.append(chr(int(raw[i + 2:i + 6], 16))); i += 6; continue
            out.append(n); i += 2; continue
        out.append(c); i += 1
    return ''.join(out)

def skip_expr(s, j):
    depth = 0
    while j < len(s):
        c = s[j]
        if c in "'\"`":
            r = parse_lit(s, j)
            if r is None: return None
            j = r[0]; continue
        if c in '{([': depth += 1
        elif c in '})]':
            if depth == 0: return j
            depth -= 1
        j += 1
    return None

def parse_lit(s, i):
    """(ende, art, roh, wert) – wert ist None bei Template mit ${…}."""
    if i >= len(s): return None
    q = s[i]
    if q in "'\"":
        j = i + 1
        while j < len(s):
            if s[j] == '\\': j += 2; continue
            if s[j] == q: raw = s[i + 1:j]; return j + 1, 'str', raw, _unesc(raw)
            if s[j] == '\n': return None
            j += 1
        return None
    if q == '`':
        j = i + 1; has = False
        while j < len(s):
            c = s[j]
            if c == '\\': j += 2; continue
            if c == '`': raw = s[i + 1:j]; return j + 1, 'tpl', raw, None if has else _unesc(raw)
            if c == '$' and j + 1 < len(s) and s[j + 1] == '{':
                k = skip_expr(s, j + 2)
                if k is None: return None
                has = True; j = k + 1; continue
            j += 1
        return None
    return None

def find_calls(s, names):
    """Liefert (name, [arg-Werte]) – Argumente, die keine einfachen Literale sind, als None."""
    pat = re.compile(r'(?<![\w.$])(' + '|'.join(map(re.escape, names)) + r')\(')
    for m in pat.finditer(s):
        p = m.end(); args = []
        while p < len(s):
            while p < len(s) and s[p] in ' \n\t': p += 1
            if p < len(s) and s[p] == ')': break
            r = parse_lit(s, p) if p < len(s) and s[p] in "'\"`" else None
            if r:
                # nur wenn das Literal das ganze Argument ist
                q = r[0]
                while q < len(s) and s[q] in ' \n\t': q += 1
                if q < len(s) and s[q] in ',)': args.append(r[3]); p = q
                else: args.append(None); e = skip_expr(s, p); p = e if e is not None else len(s)
            else:
                args.append(None); e = skip_arg(s, p); p = e if e is not None else len(s)
            if p < len(s) and s[p] == ',': p += 1; continue
            break
        yield m.group(1), args

def skip_arg(s, j):
    depth = 0
    while j < len(s):
        c = s[j]
        if c in "'\"`":
            r = parse_lit(s, j)
            if r is None: return None
            j = r[0]; continue
        if c in '{([': depth += 1
        elif c in '})]':
            if depth == 0: return j
            depth -= 1
        elif c == ',' and depth == 0: return j
        j += 1
    return None
