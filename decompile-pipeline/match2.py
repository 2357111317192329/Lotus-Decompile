#!/usr/bin/env python3
"""Aligns obfuscated members with the Lotus-Decompile reference sources.

Our side is described by the bytecode report (exact names and descriptors), so
overloaded methods never collide.  Reference members are parsed from the
decompiled reference sources, which use the same Yarn mappings and the same
Minecraft version (branch 1.21.11-18.2).
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
PREFIX = "com/xiaohe66/mc/meteor/lotus/"

sys.path.insert(0, BASE)
from match_members import (scan_class, fingerprint, similarity, norm_type,  # noqa: E402
                           load_ref_index)

PRIM = {"B": "byte", "C": "char", "D": "double", "F": "float", "I": "int",
        "J": "long", "S": "short", "Z": "boolean", "V": "void"}


def load_classmap():
    out = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        out[a] = b
    return out


def load_yarn_cls():
    return json.load(open(os.path.join(BASE, "yarn.json")))["cls"]


CLASSMAP = load_classmap()
YARNCLS = load_yarn_cls()


def simple_of_internal(internal):
    if internal in CLASSMAP:
        return CLASSMAP[internal].rsplit("/", 1)[-1].replace("$", ".")
    if internal in YARNCLS:
        return YARNCLS[internal].rsplit("/", 1)[-1].replace("$", ".")
    if internal.startswith("java/") or internal.startswith("javax/"):
        return internal.rsplit("/", 1)[-1]
    return internal.rsplit("/", 1)[-1]


def parse_desc(desc):
    """JVM descriptor -> ([param simple types], return simple type)"""
    assert desc[0] == "("
    i, params = 1, []
    while desc[i] != ")":
        arr = 0
        while desc[i] == "[":
            arr += 1
            i += 1
        if desc[i] == "L":
            j = desc.index(";", i)
            t = simple_of_internal(desc[i + 1:j])
            i = j + 1
        else:
            t = PRIM[desc[i]]
            i += 1
        params.append(norm_type(t + "[]" * arr))
    i += 1
    arr = 0
    while i < len(desc) and desc[i] == "[":
        arr += 1
        i += 1
    if desc[i] == "L":
        ret = simple_of_internal(desc[i + 1:desc.index(";", i)])
    else:
        ret = PRIM[desc[i]]
    return params, norm_type(ret + "[]" * arr)


def is_obf(name):
    return bool(re.fullmatch(r"[a-zA-Z]{1,3}", name)) and name not in ("mc", "log")


def main():
    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    refidx = load_ref_index()
    src_root = os.path.join(BASE, "decompiled-base")

    rows = []
    stats = collections.Counter()
    unmatched = []

    for c in sorted(report, key=lambda x: x["name"]):
        obf = c["name"]
        if "/mixin/" in obf:
            continue
        mapped = CLASSMAP.get(obf, obf)
        short = mapped.rsplit("/", 1)[-1].split("$")[0]
        refs = refidx.get(short)
        if not refs:
            stats["no-ref-class"] += 1
            continue
        src_path = os.path.join(src_root, mapped + ".java")
        if not os.path.exists(src_path):
            stats["no-src"] += 1
            continue

        our_methods = []
        for m in c["methods"]:
            if m["name"] in ("<init>", "<clinit>"):
                continue
            params, ret = parse_desc(m["desc"])
            our_methods.append({"name": m["name"], "desc": m["desc"],
                                "params": params, "ret": ret, "body": ""})
            if m["name"] == "values" or m["name"] == "valueOf":
                pass
        our_fields = []
        for f in c["fields"]:
            if f["access"] & 0x1000 and f["name"].startswith("this$"):
                continue
            our_fields.append({"name": f["name"], "desc": f["desc"],
                               "type": parse_desc("()" + f["desc"])[1]})

        # attach source bodies so fingerprints can be compared
        ours_text = open(src_path, encoding="utf-8").read()
        src_methods, _, _ = scan_class(ours_text, short)
        by_key = collections.defaultdict(list)
        for sm in src_methods:
            by_key[(sm["name"], tuple(sm["params"]))].append(sm)
        for om in our_methods:
            cand = by_key.get((om["name"], tuple(om["params"])), [])
            if len(cand) == 1:
                om["body"] = cand[0]["body"]
            elif len(cand) > 1:
                om["body"] = max(cand, key=lambda x: len(x["body"]))["body"]

        ref_text = open(refs[0], encoding="utf-8", errors="replace").read()
        ref_methods, ref_fields, _ = scan_class(ref_text, short)

        # ---------------------------------------------------------------- methods
        used_ref = set()
        pairs = {}
        # 1. anchors: methods that already carry their real name
        for om in our_methods:
            if is_obf(om["name"]):
                continue
            for i, rm in enumerate(ref_methods):
                if rm["name"] == om["name"] and rm["params"] == om["params"]:
                    used_ref.add(i)
                    break

        our_fp = {id(om): fingerprint(om["body"]) for om in our_methods}
        ref_fp = [fingerprint(rm["body"]) for rm in ref_methods]

        for om in our_methods:
            if not is_obf(om["name"]):
                continue
            cands = [(i, rm) for i, rm in enumerate(ref_methods) if i not in used_ref
                     and rm["params"] == om["params"] and rm["ret"] == om["ret"]]
            if not cands:
                cands = [(i, rm) for i, rm in enumerate(ref_methods) if i not in used_ref
                         and rm["params"] == om["params"]]
            if not cands:
                stats["method-no-candidate"] += 1
                unmatched.append(("%s.%s(%s)" % (mapped, om["name"], ",".join(om["params"])), refs[0]))
                continue
            if len(cands) == 1:
                pairs[(om["name"], om["desc"])] = cands[0][1]["name"]
                used_ref.add(cands[0][0])
                stats["method-signature"] += 1
                continue
            scored = sorted(((similarity(our_fp[id(om)], ref_fp[i]), i, rm) for i, rm in cands),
                            key=lambda t: -t[0])
            if scored[0][0] > 0.0 and (len(scored) == 1 or scored[0][0] > scored[1][0] * 1.25):
                pairs[(om["name"], om["desc"])] = scored[0][2]["name"]
                used_ref.add(scored[0][1])
                stats["method-fingerprint"] += 1
            else:
                stats["method-ambiguous"] += 1
                unmatched.append(("%s.%s(%s) -> %s" % (mapped, om["name"], ",".join(om["params"]),
                                 "/".join(r["name"] for _, _, r in scored)), refs[0]))

        for (mname, mdesc), new in pairs.items():
            if mname != new:
                rows.append((obf, "m", mname, mdesc, new))
                stats["method-renamed"] += 1

        # ---------------------------------------------------------------- fields
        used_rf = set()
        for om in our_fields:
            cands = [i for i, rf in enumerate(ref_fields)
                     if i not in used_rf and rf["type"] == om["type"]]
            if len(cands) == 1:
                rows.append((obf, "f", om["name"], om["desc"], ref_fields[cands[0]]["name"]))
                used_rf.add(cands[0])
                stats["field-type"] += 1
                continue
            if not cands:
                stats["field-no-candidate"] += 1
                unmatched.append(("%s.%s : %s" % (mapped, om["name"], om["type"]), refs[0]))
                continue
            best, best_score = None, 0
            for i in cands:
                rf = ref_fields[i]
                score = 0
                for om2 in our_methods:
                    if (om2["name"], om2["desc"]) not in pairs:
                        continue
                    rm2 = next((r for r in ref_methods if r["name"] == pairs[(om2["name"], om2["desc"])]), None)
                    if rm2 is None:
                        continue
                    u1 = re.search(r"\b%s\b" % re.escape(om["name"]), om2["body"]) is not None
                    u2 = re.search(r"\b%s\b" % re.escape(rf["name"]), rm2["body"]) is not None
                    score += 1 if u1 == u2 else -1
                if score > best_score:
                    best, best_score = i, score
            if best is not None:
                rows.append((obf, "f", om["name"], om["desc"], ref_fields[best]["name"]))
                used_rf.add(best)
                stats["field-usage"] += 1
            else:
                stats["field-ambiguous"] += 1
                unmatched.append(("%s.%s : %s -> %s" % (mapped, om["name"], om["type"],
                                  "/".join(ref_fields[i]["name"] for i in cands)), refs[0]))

    with open(os.path.join(BASE, "membermap_auto.tsv"), "w", encoding="utf-8") as fh:
        for r in rows:
            fh.write("\t".join(r) + "\n")
    with open(os.path.join(BASE, "unmatched.txt"), "w", encoding="utf-8") as fh:
        for a, b in unmatched:
            fh.write(a + "\t" + b + "\n")

    print("auto member renames:", len(rows))
    for k, v in sorted(stats.items()):
        print("   %-24s %d" % (k, v))


if __name__ == "__main__":
    main()
