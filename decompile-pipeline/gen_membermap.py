#!/usr/bin/env python3
"""Builds the member rename map from authoritative bytecode signals:
   - setting fields matched by their (surviving) setting name string
   - enum constants recovered from <clinit>
   - record components recovered from the ObjectMethods bootstrap recipe
"""
import json
import os
import re
import sys
import collections

BASE = os.path.dirname(os.path.abspath(__file__))
PREFIX = "com/xiaohe66/mc/meteor/lotus/"


def load_ref_index():
    """simple class name -> list of reference source paths, best branch first"""
    idx = collections.defaultdict(list)
    for ref in ("refweb", "ref182"):
        base = os.path.join(BASE, ref, "src/main/java/com/xiaohe66/mc/meteor/lotus")
        if not os.path.isdir(base):
            continue
        for root, _, files in os.walk(base):
            for f in files:
                if f.endswith(".java"):
                    idx[f[:-5]].append(os.path.join(root, f))
    return idx


ASSIGN_RE = re.compile(r"(?:this\.(\w+)|(?:final\s+)?Setting\s*<[^;]{0,300}?>\s+(\w+))\s*=")
NAME_RE = re.compile(r'\.name\("([^"]*)"\)')


def ref_setting_names(path):
    """field name -> setting name, for a reference source file"""
    text = open(path, encoding="utf-8", errors="replace").read()
    assigns = [(m.start(), m.group(1) or m.group(2)) for m in ASSIGN_RE.finditer(text)]
    out = {}
    for m in NAME_RE.finditer(text):
        pos = m.start()
        best = None
        for apos, aname in assigns:
            if apos < pos:
                best = aname
            else:
                break
        if best:
            out.setdefault(best, m.group(1))
    return out


def load_classmap():
    out = {}
    path = os.path.join(BASE, "classmap.tsv")
    for line in open(path, encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        out[a] = b
    return out


def main():
    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    by = {c["name"]: c for c in report}
    classmap = load_classmap()
    refidx = load_ref_index()

    rows = []
    stats = collections.Counter()
    for internal, c in sorted(by.items()):
        if "/mixin/" in internal:
            continue
        mapped = classmap.get(internal, internal)
        short = mapped[len(PREFIX):] if mapped.startswith(PREFIX) else mapped
        simple = short.split("/")[-1].split("$")[0]
        fdesc = {f["name"]: f["desc"] for f in c["fields"]}
        refs = refidx.get(simple, [])
        ref_path = refs[0] if refs else None

        # 1. enum constants -- authoritative
        for field, name in (c.get("enumConstants") or {}).items():
            rows.append((internal, "f", field, fdesc.get(field, "*"), name))
            stats["enum"] += 1

        # 2. record components -- authoritative
        recipe = c.get("recordRecipe")
        if recipe:
            comps = recipe.split(";")
            fields = [f["name"] for f in c["fields"]]
            if len(comps) == len(fields):
                for f, comp in zip(fields, comps):
                    rows.append((internal, "f", f, fdesc.get(f, "*"), comp))
                    stats["record"] += 1
                byfield = dict(zip(fields, comps))
                for sig, fld in (c.get("recordAccessors") or {}).items():
                    if fld in byfield:
                        mname = sig.split("(")[0]
                        mdesc = sig[len(mname):]
                        rows.append((internal, "m", mname, mdesc, byfield[fld]))
                        stats["record-accessor"] += 1
            else:
                print("!! record arity mismatch", short, len(fields), len(comps), file=sys.stderr)

        # 3. setting fields matched by setting name against the reference
        sn = c.get("settingNames") or {}
        if sn and ref_path:
            refmap = ref_setting_names(ref_path)
            rev = collections.defaultdict(list)
            for fname, sname in refmap.items():
                rev[sname].append(fname)
            for field, sname in sn.items():
                cands = rev.get(sname)
                if cands and len(cands) == 1:
                    rows.append((internal, "f", field, fdesc.get(field, "*"), cands[0]))
                    stats["setting"] += 1
                elif cands:
                    stats["setting-ambiguous"] += 1
                else:
                    stats["setting-nomatch"] += 1
        elif sn:
            stats["setting-noref"] += len(sn)

    with open(os.path.join(BASE, "membermap.tsv"), "w", encoding="utf-8") as fh:
        for r in rows:
            fh.write("\t".join(r) + "\n")
    print("member renames written:", len(rows))
    for k, v in sorted(stats.items()):
        print("   %-22s %d" % (k, v))


if __name__ == "__main__":
    main()
