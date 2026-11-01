#!/usr/bin/env python3
"""Merges the member rename maps by priority, dropping entries that would give two
members of the same class the same name (and, for methods, the same descriptor)."""
import collections
import json
import os
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_ORDER = ["membermap_manual.tsv", "membermap.tsv", "membermap_llm.tsv", "membermap_llm_r2.tsv", "membermap_fix.tsv", "membermap_auto.tsv", "membermap_auto.before.tsv"]


def main():
    order = sys.argv[1:] or DEFAULT_ORDER
    report = {c["name"]: c for c in json.load(open(os.path.join(BASE, "report_dec.json")))}

    taken = collections.defaultdict(set)   # owner -> {(kind, newName, descOrEmpty)}
    seen = set()                           # (owner, kind, oldName, desc) already named
    kept, dropped, duplicate = [], 0, 0
    for name in order:
        path = os.path.join(BASE, name)
        if not os.path.exists(path):
            continue
        for line in open(path, encoding="utf-8"):
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 5 or line.startswith("#"):
                continue
            owner, kind, old, desc, new = parts[:5]
            key = (owner, kind, old, desc)
            if key in seen:
                # a higher priority map already named this very member
                duplicate += 1
                continue
            # Java does not allow overloading by return type, so for methods the
            # collision key must be the name plus the PARAMETER types only
            if kind == "m":
                sig = (kind, new, desc[:desc.index(")") + 1])
            else:
                sig = (kind, new, "")
            if sig in taken[owner]:
                dropped += 1
                continue
            seen.add(key)
            taken[owner].add(sig)
            kept.append((owner, kind, old, desc, new))

    with open(os.path.join(BASE, "membermap_all.tsv"), "w", encoding="utf-8") as fh:
        for r in kept:
            fh.write("\t".join(r) + "\n")
    print("merged member renames: %d (duplicate entries: %d, real conflicts dropped: %d)"
          % (len(kept), duplicate, dropped))


if __name__ == "__main__":
    main()
