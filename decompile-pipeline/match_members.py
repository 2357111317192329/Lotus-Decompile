#!/usr/bin/env python3
"""Aligns obfuscated members of the Lotus 19.6 decompilation with the
Lotus-Decompile reference sources (same Minecraft version, same Yarn mappings).

Method alignment uses parameter type signatures, disambiguated by a body
fingerprint (string literals plus called method names).  Field alignment uses
the declared type plus co-occurrence in already aligned methods.
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
PREFIX = "com/xiaohe66/mc/meteor/lotus/"

MODIFIERS = {
    "public", "protected", "private", "static", "final", "abstract", "synchronized",
    "native", "default", "strictfp", "transient", "volatile", "sealed", "non-sealed",
}


# --------------------------------------------------------------------------- #
# lightweight Java member scanner
# --------------------------------------------------------------------------- #
def find_block(text, start):
    """start indexes a '{'; returns (inner_text, index_of_matching_close)"""
    depth = 0
    i = start
    while i < len(text):
        c = text[i]
        if c == '"':
            i = skip_string(text, i)
            continue
        if c == "'":
            i = skip_char(text, i)
            continue
        if c == "/" and i + 1 < len(text) and text[i + 1] == "/":
            i = text.find("\n", i)
            if i < 0:
                return text[start + 1:], len(text)
            continue
        if c == "/" and i + 1 < len(text) and text[i + 1] == "*":
            j = text.find("*/", i + 2)
            i = len(text) if j < 0 else j + 2
            continue
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return text[start + 1:i], i
        i += 1
    return text[start + 1:], len(text)


def skip_string(text, i):
    i += 1
    while i < len(text):
        if text[i] == "\\":
            i += 2
            continue
        if text[i] == '"':
            return i + 1
        i += 1
    return i


def skip_char(text, i):
    i += 1
    while i < len(text):
        if text[i] == "\\":
            i += 2
            continue
        if text[i] == "'":
            return i + 1
        i += 1
    return i


ANNOT_RE = re.compile(r"@\w+")
NESTED_RE = re.compile(r"\b(class|interface|enum|record)\s+(\w+)")


def strip_annotations(header):
    out = []
    i = 0
    while i < len(header):
        if header[i] == "@":
            m = ANNOT_RE.match(header, i)
            if not m:
                out.append(header[i])
                i += 1
                continue
            i = m.end()
            while i < len(header) and header[i].isspace():
                i += 1
            if i < len(header) and header[i] == "(":
                depth = 0
                while i < len(header):
                    if header[i] == "(":
                        depth += 1
                    elif header[i] == ")":
                        depth -= 1
                        if depth == 0:
                            i += 1
                            break
                    i += 1
            continue
        out.append(header[i])
        i += 1
    return "".join(out)


def split_top_level(s):
    parts, depth, cur = [], 0, ""
    for c in s:
        if c in "<([":
            depth += 1
        elif c in ">)]":
            depth -= 1
        if c == "," and depth == 0:
            parts.append(cur)
            cur = ""
        else:
            cur += c
    if cur.strip():
        parts.append(cur)
    return parts


def norm_type(t):
    """reduce a type expression to a comparable simple form"""
    t = t.strip()
    t = re.sub(r"<.*>", "", t, flags=re.S)
    t = t.replace("...", "[]")
    for mod in sorted(MODIFIERS, key=len, reverse=True):
        t = re.sub(r"(?<![\w$])%s(?![\w$])" % re.escape(mod), " ", t)
    t = re.sub(r"\s+", "", t)
    parts = re.split(r"[.]", t)
    return parts[-1] if parts else t


METH_RE = re.compile(r"^(?P<ret>.*?)\b(?P<name>[A-Za-z_$][\w$]*)\s*\((?P<params>.*)\)\s*(?:throws\s+[\w\s,\.]+)?$", re.S)


def parse_method(header, body, owner_short):
    h = strip_annotations(header).strip()
    m = METH_RE.match(h)
    if not m:
        return None
    ret = m.group("ret").strip()
    name = m.group("name")
    params, pnames = [], []
    for p in split_top_level(m.group("params")):
        p = p.strip()
        if not p:
            continue
        p = re.sub(r"\bfinal\b", "", p).strip().replace("...", "[]")
        toks = p.rsplit(" ", 1)
        params.append(norm_type(toks[0] if len(toks) == 2 else p))
        pnames.append(toks[1] if len(toks) == 2 else None)
    if name == owner_short and not norm_type(ret):
        return {"name": "<init>", "ret": None, "params": params,
                "body": body, "pnames": pnames}
    return {"name": name, "ret": norm_type(ret) if ret else None,
            "params": params, "body": body, "pnames": pnames}


FIELD_RE = re.compile(r"^(?P<type>.+?)\s+(?P<name>[A-Za-z_$][\w$]*)$", re.S)


def parse_field(seg):
    s = strip_annotations(seg).strip()
    if not s or "(" in s.split("=")[0]:
        return None
    left = s.split("=", 1)[0].strip()
    m = FIELD_RE.match(left)
    if not m:
        return None
    typ = m.group("type").strip()
    if not typ or typ.split()[-1] in MODIFIERS:
        return None
    return {"name": m.group("name"), "type": norm_type(typ), "raw": s}


def scan_class(text, owner_short):
    """returns (methods, fields, nested) for the first type declaration in text"""
    open_idx = text.find("{")
    inner, _ = find_block(text, open_idx)
    methods, fields, nested = [], [], {}
    i, seg_start = 0, 0
    while i < len(inner):
        c = inner[i]
        if c == '"':
            i = skip_string(inner, i)
            continue
        if c == "/" and i + 1 < len(inner) and inner[i + 1] == "/":
            j = inner.find("\n", i)
            i = len(inner) if j < 0 else j
            continue
        if c == "{":
            header = inner[seg_start:i]
            body, end = find_block(inner, i)
            nm = NESTED_RE.search(header)
            if nm:
                nested[nm.group(2)] = (header, body)
            else:
                pm = parse_method(header, body, owner_short)
                if pm:
                    methods.append(pm)
            i = end + 1
            seg_start = i
            continue
        if c == ";":
            pf = parse_field(inner[seg_start:i])
            if pf:
                fields.append(pf)
            i += 1
            seg_start = i
            continue
        i += 1
    return methods, fields, nested


# --------------------------------------------------------------------------- #
# fingerprints
# --------------------------------------------------------------------------- #
STR_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')
CALL_RE = re.compile(r"\.\s*([A-Za-z_$][\w$]*)\s*\(")
IDENT_RE = re.compile(r"\b([A-Za-z_$][\w$]{3,})\b")


def fingerprint(body):
    strs = {s for s in STR_RE.findall(body) if len(s) > 1}
    calls = set(CALL_RE.findall(body))
    idents = set(IDENT_RE.findall(body))
    return strs, calls, idents


def similarity(a, b):
    sa, ca, ia = a
    sb, cb, ib = b
    score = 0.0
    if sa or sb:
        inter = len(sa & sb)
        union = len(sa | sb)
        score += 4.0 * (inter / union if union else 0.0)
    if ca or cb:
        inter = len(ca & cb)
        union = len(ca | cb)
        score += 2.0 * (inter / union if union else 0.0)
    if ia or ib:
        inter = len(ia & ib)
        union = len(ia | ib)
        score += 1.0 * (inter / union if union else 0.0)
    return score


# --------------------------------------------------------------------------- #
def load_ref_index():
    idx = collections.defaultdict(list)
    for ref in ("ref_1_21_11-18_2-fork-1", "ref182", "refweb"):
        base = os.path.join(BASE, ref, "src/main/java/com/xiaohe66/mc/meteor/lotus")
        if not os.path.isdir(base):
            continue
        for root, _, files in os.walk(base):
            for f in files:
                if f.endswith(".java"):
                    idx[f[:-5]].append(os.path.join(root, f))
    return idx


def collect_ref_methods(path, seen=None, prefix=""):
    """recursively collect methods (including nested types) keyed by simple name"""
    if seen is None:
        seen = {}
    text = open(path, encoding="utf-8", errors="replace").read()
    short = os.path.basename(path)[:-5]
    methods, fields, nested = scan_class(text, short)
    seen.setdefault(short, {"methods": [], "fields": []})
    for m in methods:
        m["key"] = prefix + short
        seen[short]["methods"].append(m)
    for f in fields:
        seen[short]["fields"].append(f)
    return seen


def main():
    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b

    refidx = load_ref_index()
    src_root = os.path.join(BASE, "decompiled")

    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    by_obf = {c["name"]: c for c in report}

    rows = []
    stats = collections.Counter()
    unmatched_report = []

    for obf_internal, c in sorted(by_obf.items()):
        if "/mixin/" in obf_internal:
            continue
        mapped = classmap.get(obf_internal, obf_internal)
        short = mapped.split("/")[-1].split("$")[0]
        refs = refidx.get(short)
        if not refs:
            stats["no-ref-class"] += 1
            continue
        src_path = os.path.join(src_root, mapped + ".java")
        if not os.path.exists(src_path):
            stats["no-src"] += 1
            continue
        ours_text = open(src_path, encoding="utf-8").read()
        our_methods, our_fields, our_nested = scan_class(ours_text, short)

        ref_path = refs[0]
        ref_text = open(ref_path, encoding="utf-8", errors="replace").read()
        ref_methods, ref_fields, ref_nested = scan_class(ref_text, short)

        # ---- methods: identity anchors first
        used_ref = set()
        pairs = {}
        for om in our_methods:
            if not is_obf(om["name"]):
                for i, rm in enumerate(ref_methods):
                    if rm["name"] == om["name"] and sig_close(om, rm):
                        pairs[om["name"]] = rm["name"]
                        used_ref.add(i)
                        break

        our_fp = {m["name"]: fingerprint(m["body"]) for m in our_methods}
        ref_fp = [fingerprint(m["body"]) for m in ref_methods]

        # ---- signature based candidates
        for om in our_methods:
            if is_obf(om["name"]) is False:
                continue
            cands = [(i, rm) for i, rm in enumerate(ref_methods)
                     if i not in used_ref and rm["params"] == om["params"] and rm["ret"] == om["ret"]]
            if not cands:
                cands = [(i, rm) for i, rm in enumerate(ref_methods)
                         if i not in used_ref and rm["params"] == om["params"]]
            if not cands:
                stats["method-no-candidate"] += 1
                unmatched_report.append(("%s.%s(%s)" % (mapped, om["name"], ",".join(om["params"])), ref_path))
                continue
            if len(cands) == 1:
                i, rm = cands[0]
                pairs[om["name"]] = rm["name"]
                used_ref.add(i)
                stats["method-signature"] += 1
                continue
            scored = sorted(((similarity(our_fp[om["name"]], ref_fp[i]), i, rm) for i, rm in cands),
                            key=lambda t: -t[0])
            if scored[0][0] > 0 and (len(scored) == 1 or scored[0][0] > scored[1][0] * 1.25):
                _, i, rm = scored[0]
                pairs[om["name"]] = rm["name"]
                used_ref.add(i)
                stats["method-fingerprint"] += 1
            else:
                stats["method-ambiguous"] += 1
                unmatched_report.append(("%s.%s -> %s" % (mapped, om["name"],
                                       "/".join(r["name"] for _, _, r in scored)), ref_path))

        for old, new in pairs.items():
            if old != new:
                rows.append((obf_internal, "m", old, "*", new))
                stats["method-renamed"] += 1

        # ---- fields: type match plus usage inside aligned methods
        used_rf = set()
        # map our method name -> ref method name, to compare field usage
        method_pairs = dict(pairs)
        for om in our_fields:
            cands = [i for i, rf in enumerate(ref_fields)
                     if i not in used_rf and rf["type"] == om["type"]]
            if len(cands) == 1:
                rf = ref_fields[cands[0]]
                rows.append((obf_internal, "f", om["name"], "*", rf["name"]))
                used_rf.add(cands[0])
                stats["field-type"] += 1
                continue
            if not cands:
                stats["field-no-candidate"] += 1
                unmatched_report.append(("%s.%s : %s" % (mapped, om["name"], om["type"]), ref_path))
                continue
            # score by how often the field is used in methods that were aligned
            best, best_score = None, -1
            for i in cands:
                rf = ref_fields[i]
                score = 0
                for om2, rm2 in method_pairs.items():
                    a = any(om2m["name"] == om2 for om2m in our_methods)
                    our_body = next((x["body"] for x in our_methods if x["name"] == om2), "")
                    ref_body = next((x["body"] for x in ref_methods if x["name"] == rm2), "")
                    u1 = re.search(r"\b%s\b" % re.escape(om["name"]), our_body) is not None
                    u2 = re.search(r"\b%s\b" % re.escape(rf["name"]), ref_body) is not None
                    if u1 and u2:
                        score += 1
                    elif u1 != u2:
                        score -= 1
                if score > best_score:
                    best, best_score = i, score
            if best is not None and best_score > 0:
                rows.append((obf_internal, "f", om["name"], "*", ref_fields[best]["name"]))
                used_rf.add(best)
                stats["field-usage"] += 1
            else:
                stats["field-ambiguous"] += 1
                unmatched_report.append(("%s.%s : %s -> %s" % (mapped, om["name"], om["type"],
                                       "/".join(ref_fields[i]["name"] for i in cands)), ref_path))

    with open(os.path.join(BASE, "membermap_auto.tsv"), "w", encoding="utf-8") as fh:
        for r in rows:
            fh.write("\t".join(r) + "\n")
    with open(os.path.join(BASE, "unmatched.txt"), "w", encoding="utf-8") as fh:
        for a, b in unmatched_report:
            fh.write(a + "\t" + b + "\n")

    print("auto member renames:", len(rows))
    for k, v in sorted(stats.items()):
        print("   %-24s %d" % (k, v))


def is_obf(name):
    return bool(re.fullmatch(r"[a-zA-Z]{1,3}", name)) and name not in ("mc", "log")


def sig_close(a, b):
    return a["params"] == b["params"]


if __name__ == "__main__":
    main()
