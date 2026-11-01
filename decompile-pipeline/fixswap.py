#!/usr/bin/env python3
"""Finds and repairs members whose name was aligned to the wrong reference member.

Uses the body shape (called methods, string literals, fields touched).  When the
shape of our method is unique in the class and matches exactly one reference method,
but the two names differ, the reference name is the correct one.  Corrections are
collected as a name permutation so that swapped pairs are exchanged rather than
collapsed onto each other.
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from audit import load, shape, collect, MINE, REFS  # noqa: E402


def main():
    apply_fix = "--apply" in sys.argv
    mine = {k: v for k, v in collect(MINE).items() if "$" not in k}

    refpath = {}
    for name in REFS:
        base = os.path.join(BASE, name, "src/main/java/com/xiaohe66/mc/meteor/lotus")
        if not os.path.isdir(base):
            continue
        for r, _, files in os.walk(base):
            for f in files:
                if f.endswith(".java"):
                    refpath.setdefault(f[:-5], os.path.join(r, f))

    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b

    # obf (name, desc) for every member, so a correction can be written as a rename
    report = {c["name"]: c for c in json.load(open(os.path.join(BASE, "report_dec.json")))}

    findings = []
    for key in sorted(mine):
        short = key.rsplit(".", 1)[-1]
        if short not in refpath:
            continue
        ours, _, _ = load(mine[key])
        refm, _, _ = load(refpath[short])

        by_shape = collections.defaultdict(set)
        for (n, p, r), b in refm.items():
            by_shape[shape(b)].add(n)
        our_by_shape = collections.defaultdict(set)
        for (n, p, r), b in ours.items():
            our_by_shape[shape(b)].add(n)

        fixes = {}
        for (n, p, r), b in ours.items():
            sh = shape(b)
            names = by_shape.get(sh)
            if not names or len(names) != 1:
                continue
            want = next(iter(names))
            if want == n or n == short:
                continue
            if len(our_by_shape[sh]) != 1:
                continue
            informative = len(sh[0]) >= 1 or len(sh[1]) >= 2 or len(sh[2]) >= 2
            if not informative:
                continue
            fixes[n] = want

        # only keep a permutation that is consistent: no two names collapse
        targets = collections.Counter(fixes.values())
        fixes = {k: v for k, v in fixes.items() if targets[v] == 1}
        if fixes:
            findings.append((short, fixes))

    total = sum(len(f) for _, f in findings)
    print("classes with a wrong name:", len(findings), " members:", total)
    for short, fixes in findings:
        print("  %s" % short)
        for k, v in sorted(fixes.items()):
            print("      %-32s -> %s" % (k, v))

    if not apply_fix:
        print("\n(dry run; pass --apply to write membermap_fix.tsv)")
        return

    # translate (class, current name) back to the original obfuscated member
    order = ["membermap_manual.tsv", "membermap.tsv", "membermap_auto.tsv",
             "membermap_llm.tsv", "membermap_llm_r2.tsv", "membermap_fix.tsv",
             "membermap_auto.before.tsv"]
    final = collections.defaultdict(dict)
    for f in order:
        p = os.path.join(BASE, f)
        if not os.path.exists(p):
            continue
        for line in open(p, encoding="utf-8"):
            q = line.rstrip("\n").split("\t")
            if len(q) >= 5:
                final[q[0]].setdefault((q[1], q[2], q[3]), q[4])

    rows = []
    for short, fixes in findings:
        obf = next((o for o, m in classmap.items() if m.rsplit("/", 1)[-1].endswith(short)), None)
        if obf is None:
            continue
        by_cur = collections.defaultdict(list)
        for m in report[obf]["methods"]:
            if m["name"] in ("<init>", "<clinit>"):
                continue
            cur = final[obf].get(("m", m["name"], m["desc"])) or \
                  final[obf].get(("m", m["name"], "*")) or m["name"]
            by_cur[cur].append(m)
        for cur, want in fixes.items():
            ms = by_cur.get(cur, [])
            if len(ms) != 1:
                continue
            rows.append((obf, "m", ms[0]["name"], ms[0]["desc"], want))
    with open(os.path.join(BASE, "membermap_fix.tsv"), "w", encoding="utf-8") as fh:
        for r in rows:
            fh.write("\t".join(r) + "\n")
    print("\nwrote membermap_fix.tsv with", len(rows), "corrections")


if __name__ == "__main__":
    main()
