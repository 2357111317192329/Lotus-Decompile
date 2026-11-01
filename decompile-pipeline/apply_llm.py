#!/usr/bin/env python3
"""Turns the review agents' output into membermap_llm.tsv, validating every entry
against the bytecode report so that a bad suggestion cannot corrupt the output."""
import collections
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


def main():
    result_path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(BASE, "llm_results.json")
    min_conf = sys.argv[2] if len(sys.argv) > 2 else "medium"
    allowed = {"high"} if min_conf == "high" else {"high", "medium"}

    payload = json.load(open(result_path, encoding="utf-8"))
    results = payload["results"] if isinstance(payload, dict) else payload

    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b
    rev = {v: k for k, v in classmap.items()}

    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    by_obf = {c["name"]: c for c in report}

    # names already assigned, to detect collisions
    final = {}
    for obf, c in by_obf.items():
        final[obf] = {"f": set(), "m": set()}
        for f in c["fields"]:
            final[obf]["f"].add(f["name"])
        for m in c["methods"]:
            if m["name"] not in ("<init>", "<clinit>"):
                final[obf]["m"].add(m["name"])

    rows, stats = [], collections.Counter()
    for entry in results:
        idx = entry["index"]
        task = json.load(open(os.path.join(BASE, "llm_tasks", "task_%03d.json" % idx), encoding="utf-8"))
        mapped = task["class"]
        obf = rev.get(mapped)
        if obf is None:
            stats["unknown-class"] += 1
            continue
        want = {(m["kind"], m["name"], m["desc"]) for m in task["members"]}
        for r in entry.get("renames", []):
            key = (r.get("kind"), r.get("name"), r.get("desc"))
            if key not in want:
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
            namespace = final[obf][r["kind"]]
            if new in namespace:
                stats["collision"] += 1
                continue
            namespace.discard(r["name"])
            namespace.add(new)
            rows.append((obf, r["kind"], r["name"], r["desc"], new))
            stats["applied"] += 1

    seen = set()
    out = []
    for r in rows:
        if r[:4] in seen:
            continue
        seen.add(r[:4])
        out.append(r)
    with open(os.path.join(BASE, "membermap_llm.tsv"), "w", encoding="utf-8") as fh:
        for r in out:
            fh.write("\t".join(r) + "\n")
    print("llm member renames applied:", len(out))
    for k, v in sorted(stats.items()):
        print("   %-20s %d" % (k, v))


if __name__ == "__main__":
    main()
