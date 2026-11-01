#!/usr/bin/env python3
"""Repairs parameter references that the decompiler renamed behind our back.

When a MethodParameters name collides with a field, Vineflower keeps the injected
name in the signature but renames the uses in the body by appending 'x'
(`cancel` -> `cancelx`), which does not compile.  For every identifier `<p>x`
whose base `<p>` is a parameter of some method in the same file and which is never
declared, the reference is rewritten back to `<p>`.
"""
import os, re, sys

BASE = os.path.dirname(os.path.abspath(__file__))

def fix(text):
    params = set(re.findall(r"[A-Za-z_$][\w$<>\[\],. ]*?\s+([A-Za-z_$][\w$]*)\s*[,)]", text))
    changed = 0
    for m in list(re.finditer(r"(?<![\w$.])([A-Za-z_$][\w$]*)x(?![\w$])", text)):
        base = m.group(1)
        if base not in params:
            continue
        name = base + "x"
        # a real declaration starts a statement and has a type in front of it:
        # `boolean cancelx = ...`, not `this.field = cancelx;`
        if re.search(r"(?:^|[;{(])\s*[A-Za-z_$][\w$<>\[\],.]*(?:\s*<[^;{}]*?>)?\s+%s\s*[=;,)]"
                     % re.escape(name), text, re.M):
            continue
        text = re.sub(r"(?<![\w$.])%s(?![\w$])" % re.escape(name), base, text)
        changed += 1
    return text, changed

def main():
    root = os.path.join(BASE, "decompiled-2")
    total = 0
    for r, _, files in os.walk(root):
        for f in files:
            if not f.endswith(".java"):
                continue
            p = os.path.join(r, f)
            text = open(p, encoding="utf-8").read()
            new, n = fix(text)
            if n:
                open(p, "w", encoding="utf-8").write(new)
                total += n
                print("fixed %d reference(s) in %s" % (n, f))
    print("parameter references repaired:", total)

if __name__ == "__main__":
    main()
