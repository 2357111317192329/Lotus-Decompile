#!/usr/bin/env python3
"""Reports how much of the jar has been restored."""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))


def main():
    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b

    renamed = collections.defaultdict(dict)   # obf -> {(kind,name,desc): new}
    for f in ("membermap_manual.tsv", "membermap.tsv", "membermap_llm.tsv", "membermap_llm_r2.tsv", "membermap_fix.tsv", "membermap_auto.tsv", "membermap_auto.before.tsv"):
        p = os.path.join(BASE, f)
        if not os.path.exists(p):
            continue
        for line in open(p, encoding="utf-8"):
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 5:
                continue
            renamed[parts[0]].setdefault((parts[1], parts[2], parts[3]), parts[4])

    def obf(n):
        return bool(re.fullmatch(r"[a-zA-Z]{1,3}", n)) and n not in ("mc", "log")

    tot = coll = 0
    per_kind = collections.Counter()
    per_class = []
    for c in report:
        obfname = c["name"]
        fields = c["fields"]
        methods = [m for m in c["methods"] if m["name"] not in ("<init>", "<clinit>")]
        f_obf = sum(1 for f in fields if obf(f["name"]))
        m_obf = sum(1 for m in methods if obf(m["name"]))
        f_done = sum(1 for f in fields if (("f", f["name"], f["desc"]) in renamed[obfname]
                                           or (("f", f["name"], "*") in renamed[obfname])))
        m_done = sum(1 for m in methods if (("m", m["name"], m["desc"]) in renamed[obfname]
                                            or ("m", m["name"], "*") in renamed[obfname]))
        tot += f_obf + m_obf
        coll += f_done + m_done
        per_kind["fields"] += len(fields)
        per_kind["methods"] += len(methods)
        if f_obf or m_obf:
            per_class.append((f_obf + m_obf - f_done - m_done, f_obf + m_obf,
                              (c["source"] or obfname)[:-5], classmap.get(obfname, obfname)))
    per_class.sort(key=lambda t: -t[0])
    print("classes:                 %d" % len(report))
    print("  with restored names:   %d" % len(classmap))
    print("fields + methods:        %d" % (per_kind["fields"] + per_kind["methods"]))
    print("originally obfuscated:   %d" % tot)
    print("restored:                %d  (%.1f%%)" % (coll, 100.0 * coll / tot if tot else 0))
    print("still obfuscated:        %d" % (tot - coll))
    print()
    print("classes with the most remaining obfuscated members:")
    for left, total, simple, mapped in per_class[:25]:
        if left == 0:
            continue
        print("   %-42s %3d / %3d" % (simple, left, total))


if __name__ == "__main__":
    main()
