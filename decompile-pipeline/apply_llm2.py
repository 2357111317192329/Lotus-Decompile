#!/usr/bin/env python3
"""Turns the review agents' output files into membermap_llm.tsv.

Agents were asked for {"renames": [...]} but some saved the task document with a
"newName" added to every member, so both shapes are accepted.  Every entry is
validated against the bytecode report before it is applied.
"""
import collections
import glob
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
IDENT_RE = re.compile(r"^[A-Za-z_$][\w$]*$")
JAVA_KEYWORDS = {
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
    "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float",
    "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
    "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
    "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void",
    "volatile", "while", "true", "false", "null", "record", "var", "yield",
}


def extract(doc):
    """normalise an agent answer into a list of rename entries"""
    if isinstance(doc, list):
        return doc
    if not isinstance(doc, dict):
        return []
    if isinstance(doc.get("renames"), list):
        return doc["renames"]
    out = []
    for m in doc.get("members", []) or []:
        if not isinstance(m, dict):
            continue
        new = m.get("newName") or m.get("new_name") or m.get("name_new")
        if not new:
            continue
        out.append({"kind": m.get("kind"), "name": m.get("name"), "desc": m.get("desc"),
                    "newName": new, "confidence": m.get("confidence", "medium"),
                    "reason": m.get("reason", "")})
    return out


def main():
    outdir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(BASE, "llm_out")
    taskdir = sys.argv[2] if len(sys.argv) > 2 else os.path.join(BASE, "llm_tasks")
    min_conf = sys.argv[3] if len(sys.argv) > 3 else "medium"
    out_name = sys.argv[4] if len(sys.argv) > 4 else "membermap_llm.tsv"
    allowed = {"high"} if min_conf == "high" else {"high", "medium"}

    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b
    rev = {v: k for k, v in classmap.items()}

    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    by_obf = {c["name"]: c for c in report}

    final = {}
    for obf, c in by_obf.items():
        final[obf] = {"f": set(), "m": set()}
        for f in c["fields"]:
            final[obf]["f"].add(f["name"])
        for m in c["methods"]:
            if m["name"] not in ("<init>", "<clinit>"):
                final[obf]["m"].add(m["name"])

    rows, stats = [], collections.Counter()
    for path in sorted(glob.glob(os.path.join(outdir, "*.json"))):
        try:
            doc = json.load(open(path, encoding="utf-8"))
        except Exception as exc:
            stats["unreadable-file"] += 1
            continue
        entries = extract(doc)
        if not entries:
            stats["no-entries"] += 1
            continue
        # identify the class either from the document or from the task file name
        mapped = doc.get("class") if isinstance(doc, dict) else None
        if not mapped:
            base = os.path.basename(path)
            m = re.search(r"(\d+)", base)
            tp = os.path.join(taskdir, "task_%03d.json" % int(m.group(1))) if m else None
            if tp and os.path.exists(tp):
                mapped = json.load(open(tp, encoding="utf-8"))["class"]
        obf = rev.get(mapped)
        if obf is None:
            stats["unknown-class"] += 1
            continue
        want = set()
        tp = os.path.join(taskdir, "task_%03d.json" % int(re.search(r"(\d+)", os.path.basename(path)).group(1)))
        if os.path.exists(tp):
            task = json.load(open(tp, encoding="utf-8"))
            want = {(m["kind"], m["name"], m["desc"]) for m in task["members"]}
        for r in entries:
            key = (r.get("kind"), r.get("name"), r.get("desc"))
            if want and key not in want:
                stats["not-in-task"] += 1
                continue
            new = (r.get("newName") or "").strip()
            if not IDENT_RE.match(new) or new in JAVA_KEYWORDS:
                stats["invalid-identifier"] += 1
                continue
            if r.get("confidence") not in allowed:
                stats["low-confidence"] += 1
                continue
            if new == r["name"]:
                continue
            ns = final[obf][r["kind"]]
            if new in ns:
                stats["collision"] += 1
                continue
            ns.discard(r["name"])
            ns.add(new)
            rows.append((obf, r["kind"], r["name"], r["desc"], new))
            stats["applied"] += 1

    seen, out = set(), []
    for r in rows:
        if r[:4] in seen:
            continue
        seen.add(r[:4])
        out.append(r)
    with open(os.path.join(BASE, out_name), "w", encoding="utf-8") as fh:
        for r in out:
            fh.write("\t".join(r) + "\n")
    print("llm member renames applied:", len(out))
    for k, v in sorted(stats.items()):
        print("   %-20s %d" % (k, v))


if __name__ == "__main__":
    main()
