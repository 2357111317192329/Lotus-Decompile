#!/usr/bin/env python3
"""Detects and repairs members that would end up with the same name and descriptor.

The rename maps are produced independently (string-derived, structural, LLM) and are
merged by priority, which can let two different members of one class collapse onto the
same signature.  Such an entry is dropped, starting with the least authoritative map.
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
FILES = ["membermap.tsv", "membermap_auto.tsv", "membermap_llm.tsv", "membermap_llm_r2.tsv"]


def load(path):
    rows = []
    if not os.path.exists(path):
        return rows
    for line in open(path, encoding="utf-8"):
        parts = line.rstrip("\n").split("\t")
        if len(parts) >= 5 and not line.startswith("#"):
            rows.append(parts[:5])
    return rows


def main():
    report = {c["name"]: c for c in json.load(open(os.path.join(BASE, "report_dec.json")))}
    maps = {f: load(os.path.join(BASE, f)) for f in FILES}

    def final_map(drop):
        out = collections.defaultdict(dict)
        for f in FILES:
            for owner, kind, name, desc, new in maps[f]:
                if (f, owner, kind, name, desc) in drop:
                    continue
                out[owner].setdefault((kind, name, desc), new)
        return out

    drop = set()
    for _ in range(200):
        fmap = final_map(drop)
        clashes = []
        for owner, entries in fmap.items():
            c = report.get(owner)
            if not c:
                continue
            seen = {}
            members = [("f", x["name"], x["desc"]) for x in c["fields"]]
            members += [("m", x["name"], x["desc"]) for x in c["methods"]
                        if x["name"] not in ("<init>", "<clinit>")]
            for kind, name, desc in members:
                fin = entries.get((kind, name, desc), entries.get((kind, name, "*"), name))
                sig = (kind, fin, desc if kind == "m" else "")
                if sig in seen:
                    clashes.append((owner, kind, name, desc, sig))
                else:
                    seen[sig] = (name, desc)
        if not clashes:
            break
        # drop the least authoritative contributing entry for each clash
        for owner, kind, name, desc, sig in clashes:
            for f in reversed(FILES):
                for row in maps[f]:
                    if row[0] == owner and row[1] == kind and row[2] == name and row[3] == desc:
                        drop.add((f,) + tuple(row[:4]))
                        break
                else:
                    continue
                break

    for f in FILES:
        kept = [r for r in maps[f] if (f,) + tuple(r[:4]) not in drop]
        if len(kept) != len(maps[f]):
            with open(os.path.join(BASE, f), "w", encoding="utf-8") as fh:
                for r in kept:
                    fh.write("\t".join(r) + "\n")
            print("%s: dropped %d conflicting entries" % (f, len(maps[f]) - len(kept)))
    if not drop:
        print("no conflicting member names")


if __name__ == "__main__":
    main()
