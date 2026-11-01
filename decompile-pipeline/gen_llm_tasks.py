#!/usr/bin/env python3
"""Builds the per-class alignment tasks handed to the review agents."""
import collections
import json
import os
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)

PREFIX = "com/xiaohe66/mc/meteor/lotus/"


def main():
    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b
    rev = {v: k for k, v in classmap.items()}

    refroot = {
        "ref182": os.path.join(BASE, "ref182/src/main/java/com/xiaohe66/mc/meteor/lotus"),
        "fork1": os.path.join(BASE, "ref_1_21_11-18_2-fork-1/src/main/java/com/xiaohe66/mc/meteor/lotus"),
        "refweb": os.path.join(BASE, "refweb/src/main/java/com/xiaohe66/mc/meteor/lotus"),
    }
    refidx = collections.defaultdict(dict)
    for name, root in refroot.items():
        for r, _, files in os.walk(root):
            for f in files:
                if f.endswith(".java"):
                    refidx[f[:-5]][name] = os.path.join(r, f)

    tasks = collections.OrderedDict()
    for line in open(os.path.join(BASE, "unmatched.txt"), encoding="utf-8"):
        line = line.rstrip("\n")
        if not line:
            continue
        kind, mapped, name, desc, extra = line.split("\t")
        short = mapped.rsplit("/", 1)[-1].split("$")[0]
        t = tasks.setdefault(mapped, {"class": mapped, "short": short, "members": []})
        t["members"].append({"kind": kind, "name": name, "desc": desc, "type": extra})

    out = []
    for mapped, t in tasks.items():
        src = os.path.join(BASE, "decompiled", mapped + ".java")
        if not os.path.exists(src):
            continue
        refs = dict(refidx.get(t["short"], {}))
        out.append({
            "class": mapped,
            "source": src,
            "ref_1_21_11": refs.get("ref182"),
            "ref_26_1_2": refs.get("refweb"),
            "members": t["members"],
        })
    json.dump(out, open(os.path.join(BASE, "llm_tasks.json"), "w"), indent=1)
    print("classes needing review:", len(out))
    print("members needing review:", sum(len(t["members"]) for t in out))
    for t in out[:5]:
        print("  ", t["class"], len(t["members"]), t["ref_1_21_11"] is not None)


if __name__ == "__main__":
    main()
