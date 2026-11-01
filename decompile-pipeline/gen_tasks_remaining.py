#!/usr/bin/env python3
"""Builds review tasks for every member that is still obfuscated after all
currently applied rename maps."""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)

PREFIX = "com/xiaohe66/mc/meteor/lotus/"
SKIP = re.compile(r"^(\$|this\$|VAL\$|lambda\$|access\$|values$|valueOf$)")


def main():
    outdir = sys.argv[1] if len(sys.argv) > 1 else "llm_tasks_r2"
    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b

    renamed = collections.defaultdict(set)
    for f in ("membermap.tsv", "membermap_auto.tsv", "membermap_llm.tsv"):
        p = os.path.join(BASE, f)
        if not os.path.exists(p):
            continue
        for line in open(p, encoding="utf-8"):
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 5:
                renamed[parts[0]].add((parts[1], parts[2], parts[3]))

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

    def obf(n):
        return bool(re.fullmatch(r"[a-zA-Z]{1,3}", n)) and n not in ("mc", "log")

    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    tasks = []
    for c in sorted(report, key=lambda x: x["name"]):
        obfname = c["name"]
        if "/mixin/" in obfname:
            continue
        mapped = classmap.get(obfname, obfname)
        src = os.path.join(BASE, "decompiled", mapped + ".java")
        if not os.path.exists(src):
            continue
        members = []
        for f in c["fields"]:
            if not obf(f["name"]) or SKIP.match(f["name"]):
                continue
            if ("f", f["name"], f["desc"]) in renamed[obfname] or ("f", f["name"], "*") in renamed[obfname]:
                continue
            members.append({"kind": "f", "name": f["name"], "desc": f["desc"],
                            "type": f["desc"]})
        for m in c["methods"]:
            if m["name"] in ("<init>", "<clinit>") or not obf(m["name"]) or SKIP.match(m["name"]):
                continue
            if ("m", m["name"], m["desc"]) in renamed[obfname] or ("m", m["name"], "*") in renamed[obfname]:
                continue
            members.append({"kind": "m", "name": m["name"], "desc": m["desc"],
                            "type": m["desc"]})
        if not members:
            continue
        short = mapped.rsplit("/", 1)[-1].split("$")[0]
        refs = dict(refidx.get(short, {}))
        tasks.append({"class": mapped, "source": src,
                      "ref_1_21_11": refs.get("ref182"),
                      "ref_26_1_2": refs.get("refweb"),
                      "members": members})

    d = os.path.join(BASE, outdir)
    if os.path.exists(d):
        import shutil
        shutil.rmtree(d)
    os.makedirs(d)
    for i, t in enumerate(tasks):
        json.dump(t, open(os.path.join(d, "task_%03d.json" % i), "w"), indent=1, ensure_ascii=False)
    print("task files:", len(tasks), "->", outdir)
    print("members:", sum(len(t["members"]) for t in tasks))
    print("without any reference:", sum(1 for t in tasks if not t["ref_1_21_11"] and not t["ref_26_1_2"]))


if __name__ == "__main__":
    main()
