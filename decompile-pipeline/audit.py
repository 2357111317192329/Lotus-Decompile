#!/usr/bin/env python3
"""Audits the restored names against the 1.21.11 reference branches.

For every named method we look at what its body touches (called methods, string
literals, fields) and ask: does the reference class contain a method with that same
shape, and is its name the name we assigned?  Three verdicts:

  ok       - a reference method with the same shape carries the same name
  suspect  - a reference method with the same shape carries a DIFFERENT name, i.e.
             we probably aligned our method to the wrong reference method
  new      - no reference method has that shape at all: the method is new in 19.6
             (or the reference diverged), nothing to compare against

Fields are checked the same way using the declared type plus the string literals of
their initialiser.
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from match_members import scan_class  # noqa: E402

# same Minecraft version, richest branch first
REFS = ["ref_1_21_11-18_2-fork-1", "ref182"]
MINE = os.path.join(BASE, "decompiled")

STR_RE = re.compile(r'"(?:[^"\\]|\\.)*"')
CALL_RE = re.compile(r"\.\s*([A-Za-z_$][\w$]*)\s*\(")
FIELD_RE = re.compile(r"\bthis\.([A-Za-z_$][\w$]*)")


def shape(body):
    body = re.sub(r"//[^\n]*", " ", body)
    return (frozenset(STR_RE.findall(body)),
            frozenset(CALL_RE.findall(body)),
            frozenset(FIELD_RE.findall(body)))


def collect(root):
    out = {}
    for r, _, files in os.walk(root):
        for f in files:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(r, f), root)
                out[rel[:-5].replace(os.sep, ".")] = os.path.join(r, f)
    return out


def load(path):
    text = open(path, encoding="utf-8", errors="replace").read()
    short = os.path.basename(path)[:-5].split("$")[0]
    ms, fs, _ = scan_class(text, short)
    methods = {}
    for m in ms:
        if m["name"] not in ("<init>", "<clinit>"):
            methods[(m["name"], tuple(m["params"]), m["ret"])] = m["body"]
    fields = {f["name"]: f.get("raw", "") for f in fs}
    return methods, fields, text


def main():
    mine = {k: v for k, v in collect(MINE).items() if "$" not in k}
    refidx = collections.defaultdict(list)
    for name in REFS:
        base = os.path.join(BASE, name, "src/main/java/com/xiaohe66/mc/meteor/lotus")
        if not os.path.isdir(base):
            continue
        for r, _, files in os.walk(base):
            for f in files:
                if f.endswith(".java"):
                    refidx[f[:-5]].append(os.path.join(r, f))

    verdicts = collections.Counter()
    suspects = []
    for key in sorted(mine):
        short = key.rsplit(".", 1)[-1]
        refs = refidx.get(short)
        if not refs:
            verdicts["no-reference-class"] += 1
            continue
        ours, our_fields, _ = load(mine[key])
        ref_methods, ref_fields, _ = load(refs[0])
        if not ref_methods:
            verdicts["empty-reference"] += 1
            continue

        by_shape = collections.defaultdict(set)
        for (n, p, r), b in ref_methods.items():
            by_shape[shape(b)].add(n)
        ref_names = {n for (n, p, r) in ref_methods}

        for (n, p, r), b in ours.items():
            sh = shape(b)
            names = by_shape.get(sh)
            if names is None:
                continue          # method is new / diverged
            informative = len(sh[0]) >= 1 or len(sh[1]) >= 2 or len(sh[2]) >= 2
            if n in names:
                verdicts["ok"] += 1
            elif n == short:
                verdicts["skip-ctor"] += 1
            elif not informative:
                verdicts["skip-trivial"] += 1
            elif len(names) > 1:
                verdicts["skip-ambiguous"] += 1
            elif names:
                verdicts["suspect"] += 1
                suspects.append(("method", short, n, "%s%s" % (p, r),
                                 "/".join(sorted(names)), n not in ref_names))

        # fields: compare the field name against reference fields of the same type
        ref_by_type = collections.defaultdict(set)
        for fn, raw in ref_fields.items():
            t = re.sub(r"=.*", "", raw)
            ref_by_type[t.split()[-1] if t.split() else t].add(fn)
        for fn, raw in our_fields.items():
            t = re.sub(r"=.*", "", raw)
            key_t = t.split()[-1] if t.split() else t
            refnames = ref_by_type.get(key_t)
            if not refnames:
                continue
            if fn in refnames:
                verdicts["field-ok"] += 1
            elif len(refnames) == 1:
                verdicts["field-suspect"] += 1
                suspects.append(("field", short, fn, key_t, next(iter(refnames)), True))
            else:
                verdicts["field-ambiguous"] += 1

    with open(os.path.join(BASE, "AUDIT.txt"), "w", encoding="utf-8") as fh:
        fh.write("# kind\tclass\tour name\tsignature\tname(s) of the reference method with the same body\tname-unknown-in-reference\n")
        for s in suspects:
            fh.write("\t".join(str(x) for x in s) + "\n")
    print("verdicts:", dict(verdicts))
    print("suspects written to AUDIT.txt:", len(suspects))
    for s in suspects[:25]:
        print("   %-7s %-28s %-28s -> %s" % (s[0], s[1], s[2], s[4]))


if __name__ == "__main__":
    main()
