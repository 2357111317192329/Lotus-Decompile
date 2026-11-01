#!/usr/bin/env python3
"""Iterative member alignment between the obfuscated Lotus 19.6 class and the
Lotus-Decompile reference source of the same Minecraft version.

Rules are applied repeatedly until a fixpoint is reached, because each rule
feeds the next: fields matched by type let accessor methods be matched by the
field they read, and matched methods then pin down the remaining fields.
"""
import collections
import json
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from match_members import scan_class, norm_type, MODIFIERS  # noqa: E402
from match2 import parse_desc, load_classmap, load_ref_index, is_obf  # noqa: E402

THIS_FIELD_RE = re.compile(r"\bthis\.([A-Za-z_$][\w$]*)")
SIMPLE_FIELD_RE = re.compile(r"(?<![\w.$])([A-Za-z_$][\w$]*)(?![\w$(])")
STR_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')
CALL_RE = re.compile(r"\.\s*([A-Za-z_$][\w$]*)\s*\(")
IDENT_RE = re.compile(r"\b([A-Za-z_$][\w$]{2,})\b")
KEYWORDS = {
    "this", "super", "null", "true", "false", "new", "return", "if", "else", "for", "while",
    "do", "switch", "case", "break", "continue", "int", "long", "double", "float", "boolean",
    "char", "byte", "short", "void", "class", "interface", "enum", "record", "public", "private",
    "protected", "static", "final", "abstract", "synchronized", "try", "catch", "finally",
    "throw", "throws", "instanceof", "extends", "implements", "package", "import", "var",
}


def strip_this(body):
    return body.replace("this.", "")


def field_reads(body, name):
    return re.search(r"(?<![\w.$])%s(?![\w$])" % re.escape(name), strip_this(body)) is not None


def our_field_reads(body):
    return set(THIS_FIELD_RE.findall(body))


def fp(body, field_map=None, method_map=None):
    """fingerprint of a body, optionally after applying the current rename maps"""
    if field_map:
        for old, new in field_map.items():
            body = re.sub(r"(?<![\w$])%s(?![\w$])" % re.escape(old), new, body)
    strs = {s for s in STR_RE.findall(body) if len(s) > 1}
    calls = set(CALL_RE.findall(body))
    idents = {i for i in IDENT_RE.findall(body) if i not in KEYWORDS}
    return strs, calls, idents


def sim(a, b):
    score = 0.0
    for w, (x, y) in zip((4.0, 2.0, 1.0), zip(a, b)):
        u = len(x | y)
        if u:
            score += w * len(x & y) / u
    return score


def lcs_align(a_tokens, b_tokens):
    """longest common subsequence over member type tokens -> index pairs"""
    n, m = len(a_tokens), len(b_tokens)
    dp = [[0] * (m + 1) for _ in range(n + 1)]
    for i in range(n - 1, -1, -1):
        for j in range(m - 1, -1, -1):
            if a_tokens[i] == b_tokens[j]:
                dp[i][j] = dp[i + 1][j + 1] + 1
            else:
                dp[i][j] = max(dp[i + 1][j], dp[i][j + 1])
    pairs, i, j = [], 0, 0
    while i < n and j < m:
        if a_tokens[i] == b_tokens[j]:
            pairs.append((i, j))
            i += 1
            j += 1
        elif dp[i + 1][j] >= dp[i][j + 1]:
            i += 1
        else:
            j += 1
    return pairs


class ClassAligner:
    def __init__(self, obf, mapped, report_class, ref_path, src_path):
        self.obf = obf
        self.mapped = mapped
        self.short = mapped.rsplit("/", 1)[-1].split("$")[0]
        self.ref_path = ref_path
        self.our_methods = []
        for m in report_class["methods"]:
            if m["name"] == "<clinit>":
                continue
            params, ret = parse_desc(m["desc"])
            self.our_methods.append({"name": m["name"], "desc": m["desc"],
                                     "params": params, "ret": ret, "body": ""})
        self.our_fields = [{"name": f["name"], "desc": f["desc"],
                            "type": parse_desc("()" + f["desc"])[1]}
                           for f in report_class["fields"] if not f["name"].startswith("this$")]
        ours_text = open(src_path, encoding="utf-8")
        src_methods, src_fields, _ = scan_class(ours_text.read(), self.short)
        by_key = collections.defaultdict(list)
        for sm in src_methods:
            by_key[(sm["name"], tuple(sm["params"]))].append(sm)
        for om in self.our_methods:
            cand = by_key.get((om["name"], tuple(om["params"])), [])
            om["body"] = max(cand, key=lambda x: len(x["body"]))["body"] if cand else ""
        for of in self.our_fields:
            for sf in src_fields:
                if sf["name"] == of["name"]:
                    of["body"] = sf.get("raw", "")
                    break
            else:
                of["body"] = ""

        ref_text = open(ref_path, encoding="utf-8", errors="replace").read()
        self.ref_methods, self.ref_fields, _ = scan_class(ref_text, self.short)

        self.m_field = {}     # our field name -> ref field name
        self.m_method = {}    # (our method name, desc) -> ref method name
        self.m_ref = {}       # (our method name, desc) -> reference method dict
        self.stats = collections.Counter()
        self.unmatched = []

    # ------------------------------------------------------------------ rules
    def rule_field_by_order(self):
        """ProGuard keeps declaration order; align the still unknown fields by type"""
        ours = [f for f in self.our_fields if f["name"] not in self.m_field]
        used = set(self.m_field.values())
        refs = [f for f in self.ref_fields if f["name"] not in used]
        if not ours or not refs:
            return 0
        if [f["type"] for f in ours] != [f["type"] for f in refs]:
            return 0
        for a, b in zip(ours, refs):
            self.m_field[a["name"]] = b["name"]
        self.stats["field-by-order"] += len(ours)
        return len(ours)

    def _shape(self, body):
        """what a method touches: fields accessed and methods called"""
        fields = tuple(sorted(set(THIS_FIELD_RE.findall(body))))
        calls = tuple(sorted(set(CALL_RE.findall(body))))
        return (fields, calls)

    def rule_method_by_order(self):
        """align by declaration order using the parameter and return types"""
        ours = [m for m in self.our_methods
                if is_obf(m["name"]) and (m["name"], m["desc"]) not in self.m_method]
        used = set(self.m_method.values())
        refs = [m for m in self.ref_methods if m["name"] not in used]
        if not ours or not refs:
            return 0
        pairs = lcs_align([(tuple(m["params"]), m["ret"]) for m in ours],
                          [(tuple(m["params"]), m["ret"]) for m in refs])
        n = 0
        for i, j in pairs:
            self.m_method[(ours[i]["name"], ours[i]["desc"])] = refs[j]["name"]
            self.m_ref[(ours[i]["name"], ours[i]["desc"])] = refs[j]
            n += 1
        if n:
            self.stats["method-by-order"] += n
        return n

    def rule_method_by_exact_shape(self):
        """highest confidence: the body touches the same fields and calls the same
        methods, and that shape is unique on both sides"""
        ours = [m for m in self.our_methods
                if is_obf(m["name"]) and (m["name"], m["desc"]) not in self.m_method]
        used = set(self.m_method.values())
        refs = [m for m in self.ref_methods if m["name"] not in used]
        def shape(m):
            body = m.get("body", "")
            return (tuple(sorted(set(THIS_FIELD_RE.findall(body)))),
                    tuple(sorted(set(CALL_RE.findall(body)))))
        og, rg = collections.defaultdict(list), collections.defaultdict(list)
        for m in ours:
            og[shape(m)].append(m)
        for m in refs:
            rg[shape(m)].append(m)
        n = 0
        for sh, ms in og.items():
            if len(ms) != 1 or (not sh[0] and not sh[1]):
                continue
            rs = rg.get(sh)
            if not rs or len(rs) != 1:
                continue
            if ms[0]["params"] != rs[0]["params"]:
                continue
            self.m_method[(ms[0]["name"], ms[0]["desc"])] = rs[0]["name"]
            self.m_ref[(ms[0]["name"], ms[0]["desc"])] = rs[0]
            used.add(rs[0]["name"])
            n += 1
        if n:
            self.stats["method-by-shape"] += n
        return n

    def rule_anchor_methods(self):
        n = 0
        for om in self.our_methods:
            if is_obf(om["name"]) or (om["name"], om["desc"]) in self.m_method:
                continue
            for rm in self.ref_methods:
                if rm["name"] == om["name"] and rm["params"] == om["params"]:
                    self.m_method[(om["name"], om["desc"])] = rm["name"]
                    self.m_ref[(om["name"], om["desc"])] = rm
                    n += 1
                    break
        if n:
            self.stats["anchor-method"] += n
        return n

    def rule_anchor_fields(self):
        n = 0
        for of in self.our_fields:
            if is_obf(of["name"]) or of["name"] in self.m_field:
                continue
            for rf in self.ref_fields:
                if rf["name"] == of["name"] and rf["type"] == of["type"]:
                    self.m_field[of["name"]] = rf["name"]
                    n += 1
                    break
        if n:
            self.stats["anchor-field"] += n
        return n

    def rule_field_by_string(self):
        """fields whose initialiser carries a distinctive string literal"""
        n = 0
        used = set(self.m_field.values())
        for of in self.our_fields:
            if of["name"] in self.m_field:
                continue
            strs = {s for s in STR_RE.findall(of.get("body", "")) if len(s) > 1}
            if not strs:
                continue
            cands = [rf for rf in self.ref_fields
                     if rf["name"] not in used and rf["type"] == of["type"]
                     and strs <= {s for s in STR_RE.findall(rf.get("raw", "")) if len(s) > 1}]
            if len(cands) == 1:
                self.m_field[of["name"]] = cands[0]["name"]
                used.add(cands[0]["name"])
                n += 1
        if n:
            self.stats["field-by-string"] += n
        return n

    def rule_field_type(self):
        n = 0
        used = set(self.m_field.values())
        for of in self.our_fields:
            if of["name"] in self.m_field:
                continue
            cands = [rf for rf in self.ref_fields if rf["type"] == of["type"] and rf["name"] not in used]
            if len(cands) == 1:
                self.m_field[of["name"]] = cands[0]["name"]
                used.add(cands[0]["name"])
                n += 1
        if n:
            self.stats["field-type"] += n
        return n

    def rule_method_by_field(self):
        n = 0
        used = set(self.m_method.values())
        for om in self.our_methods:
            key = (om["name"], om["desc"])
            if key in self.m_method or not is_obf(om["name"]):
                continue
            reads = our_field_reads(om["body"])
            if not reads:
                continue
            mapped_reads = {self.m_field[f] for f in reads if f in self.m_field}
            if len(mapped_reads) != len(reads):
                continue
            cands = []
            for rm in self.ref_methods:
                if rm["name"] in used or rm["params"] != om["params"]:
                    continue
                body = strip_this(rm["body"])
                if all(field_reads(body, f) for f in mapped_reads):
                    cands.append(rm)
            if len(cands) == 1:
                self.m_method[key] = cands[0]["name"]
                self.m_ref[key] = cands[0]
                used.add(cands[0]["name"])
                n += 1
        if n:
            self.stats["method-by-field"] += n
        return n

    def rule_method_by_signature(self):
        n = 0
        used = set(self.m_method.values())
        for om in self.our_methods:
            key = (om["name"], om["desc"])
            if key in self.m_method or not is_obf(om["name"]):
                continue
            cands = [rm for rm in self.ref_methods if rm["name"] not in used
                     and rm["params"] == om["params"] and rm["ret"] == om["ret"]]
            if not cands:
                cands = [rm for rm in self.ref_methods if rm["name"] not in used
                         and rm["params"] == om["params"]]
            if not cands:
                continue
            if len(cands) == 1:
                self.m_method[key] = cands[0]["name"]
                self.m_ref[key] = cands[0]
                used.add(cands[0]["name"])
                n += 1
                continue
            mine = fp(om["body"], self.m_field)
            scored = sorted(((sim(mine, fp(rm["body"], self.m_field)), rm) for rm in cands),
                            key=lambda t: -t[0])
            if scored[0][0] > 0.05 and scored[0][0] > scored[1][0] * 1.4:
                self.m_method[key] = scored[0][1]["name"]
                self.m_ref[key] = scored[0][1]
                used.add(scored[0][1]["name"])
                n += 1
        if n:
            self.stats["method-by-signature"] += n
        return n

    def rule_field_by_usage(self):
        """pin down unknown fields by which aligned methods use them"""
        n = 0
        used = set(self.m_field.values())
        for of in self.our_fields:
            if of["name"] in self.m_field:
                continue
            cands = [rf for rf in self.ref_fields if rf["type"] == of["type"] and rf["name"] not in used]
            if not cands:
                continue
            best, best_score = None, 0
            for rf in cands:
                score = 0
                for om in self.our_methods:
                    key = (om["name"], om["desc"])
                    if key not in self.m_method:
                        continue
                    rm = next((r for r in self.ref_methods if r["name"] == self.m_method[key]), None)
                    if rm is None:
                        continue
                    u1 = field_reads(om["body"], of["name"])
                    u2 = field_reads(rm["body"], rf["name"])
                    score += 1 if u1 == u2 else -1
                if score > best_score:
                    best, best_score = rf, score
            if best is not None and best_score > 0:
                self.m_field[of["name"]] = best["name"]
                used.add(best["name"])
                n += 1
        if n:
            self.stats["field-by-usage"] += n
        return n

    def run(self):
        for _ in range(8):
            changed = 0
            changed += self.rule_anchor_methods()
            changed += self.rule_anchor_fields()
            changed += self.rule_field_by_string()
            changed += self.rule_field_by_order()
            changed += self.rule_method_by_exact_shape()
            changed += self.rule_field_type()
            changed += self.rule_method_by_field()
            changed += self.rule_method_by_signature()
            changed += self.rule_method_by_order()
            changed += self.rule_field_by_usage()
            if changed == 0:
                break
        for om in self.our_methods:
            if is_obf(om["name"]) and (om["name"], om["desc"]) not in self.m_method:
                self.unmatched.append(("m", om["name"], om["desc"], om["params"]))
        for of in self.our_fields:
            if is_obf(of["name"]) and of["name"] not in self.m_field:
                self.unmatched.append(("f", of["name"], of["desc"], of["type"]))
        return self.m_field, self.m_method


def main():
    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    classmap = load_classmap()
    refidx = load_ref_index()
    src_root = os.path.join(BASE, "decompiled-base")

    # members already renamed from authoritative string signals
    already = set()
    mpath = os.path.join(BASE, "membermap.tsv")
    if os.path.exists(mpath):
        for line in open(mpath, encoding="utf-8"):
            p = line.rstrip("\n").split("\t")
            if len(p) >= 4:
                already.add((p[0], p[1], p[2]))

    rows = []
    rows_p = []
    summary = collections.Counter()
    unmatched_lines = []
    for c in sorted(report, key=lambda x: x["name"]):
        obf = c["name"]
        if "/mixin/" in obf:
            continue
        mapped = classmap.get(obf, obf)
        short = mapped.rsplit("/", 1)[-1].split("$")[0]
        refs = refidx.get(short)
        src_path = os.path.join(src_root, mapped + ".java")
        if not refs or not os.path.exists(src_path):
            summary["no-reference"] += 1
            continue
        # the two 1.21.11 references are different states of the 18.2 code base, so
        # neither wins everywhere: align against each and keep the richer result
        candidates = [r for r in refs if "26.1.2" not in r] or refs
        best = None
        for rp in candidates:
            cand = ClassAligner(obf, mapped, c, rp, src_path)
            fm, mm = cand.run()
            score = (len(fm) + len(mm), -cand.stats["method-by-order"])
            if best is None or score > best[0]:
                best = (score, cand)
        a = best[1]
        fm, mm = a.m_field, a.m_method
        summary.update(a.stats)
        for old, new in fm.items():
            if old != new:
                desc = next((f["desc"] for f in a.our_fields if f["name"] == old), "*")
                rows.append((obf, "f", old, desc, new))
        for (old, desc), new in mm.items():
            if old != new:
                rows.append((obf, "m", old, desc, new))
        for om in a.our_methods:
            rm = a.m_ref.get((om["name"], om["desc"]))
            if not rm:
                continue
            names = rm.get("pnames") or []
            if len(names) != len(om["params"]) or not names or not all(names):
                continue
            rows_p.append((obf, om["name"], om["desc"], "|".join(names)))

        for kind, name, desc, extra in a.unmatched:
            if (obf, kind, name) in already:
                summary["already-mapped"] += 1
                continue
            if name.startswith("$") or name.startswith("this$") or name.startswith("VAL$"):
                summary["synthetic"] += 1
                continue
            unmatched_lines.append("%s\t%s\t%s\t%s\t%s" % (kind, mapped, name, desc, extra))

    with open(os.path.join(BASE, "membermap_auto.tsv"), "w", encoding="utf-8") as fh:
        for r in rows:
            fh.write("\t".join(r) + "\n")
    with open(os.path.join(BASE, "parammap.tsv"), "w", encoding="utf-8") as fh:
        seen = set()
        for r in rows_p:
            if r[:3] in seen:
                continue
            seen.add(r[:3])
            fh.write("\t".join(r) + "\n")
    with open(os.path.join(BASE, "unmatched.txt"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(sorted(unmatched_lines)))
    print("auto member renames:", len(rows))
    for k, v in sorted(summary.items()):
        print("   %-22s %d" % (k, v))
    print("parameter name sets:", len(rows_p))
    print("still unmatched:", len(unmatched_lines))


if __name__ == "__main__":
    main()
