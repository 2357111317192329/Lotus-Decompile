#!/usr/bin/env python3
"""Finds methods whose name was aligned to the wrong reference method.

For every method we look for a reference method of the same class with an identical
API fingerprint (same called methods, same string literals, same fields touched).
When exactly one such reference method exists and its name differs, the project
named our method after some other reference method and the pair's reference name is
the correct one.  Corrections are keyed by the original obfuscated member.
"""
import collections, json, os, sys
BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from diffver3 import collect, load, fp, MINE
from match_members import load_ref_index

def main():
    report = {c["name"]: c for c in json.load(open(os.path.join(BASE, "report_dec.json")))}
    classmap, rev = {}, {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b; rev[b] = a
    refidx = load_ref_index()
    mine = {k: v for k, v in collect(MINE).items() if "$" not in k}

    final = collections.defaultdict(dict)
    for f in ("membermap.tsv","membermap_auto.tsv","membermap_llm.tsv",
              "membermap_llm_r2.tsv","membermap_manual.tsv"):
        p = os.path.join(BASE, f)
        if not os.path.exists(p): continue
        for line in open(p, encoding="utf-8"):
            r = line.rstrip("\n").split("\t")
            if len(r) >= 5: final[r[0]].setdefault((r[1], r[2], r[3]), r[4])

    def fname(owner, name, desc):
        return final[owner].get(("m", name, desc)) or final[owner].get(("m", name, "*")) or name

    rows, notes = [], []
    for key in sorted(mine):
        obf = rev.get(key)
        if obf is None or obf not in report: continue
        refs = refidx.get(key.rsplit(".", 1)[-1])
        if not refs: continue
        ours, _, _ = load(mine[key])
        refm, _, _ = load(refs[0])
        ref_by_fp = collections.defaultdict(list)
        for (rn, rp, rr), body in refm.items():
            ref_by_fp[fp(body)].append(rn)
        by_cur = collections.defaultdict(list)
        for m in report[obf]["methods"]:
            if m["name"] in ("<init>", "<clinit>"): continue
            by_cur[fname(obf, m["name"], m["desc"])].append(m)
        local = []
        for (cur, params, ret), body in ours.items():
            cands = ref_by_fp.get(fp(body), [])
            if len(cands) != 1: continue
            want = cands[0]
            if want == cur: continue
            ms = by_cur.get(cur, [])
            if len(ms) != 1: continue
            local.append((obf, "m", ms[0]["name"], ms[0]["desc"], want, key.rsplit(".",1)[-1], cur))
        # drop ambiguous groups (two of our methods claiming the same reference name)
        tgt = collections.Counter(r[4] for r in local)
        for r in local:
            if tgt[r[4]] > 1: continue
            rows.append(r[:5]); notes.append((r[5], r[6], r[4]))
    seen, out = set(), []
    for r in rows:
        if r[1:4] in seen: continue
        seen.add(r[1:4]); out.append(r)
    open(os.path.join(BASE, "membermap_fix.tsv"), "w", encoding="utf-8").write(
        "".join("\t".join(r) + "\n" for r in out))
    print("corrections:", len(out))
    for c, cur, want in notes[:30]:
        print("   %-22s %-26s -> %s" % (c, cur, want))

main()
