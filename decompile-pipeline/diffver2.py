#!/usr/bin/env python3
"""Structural comparison of Lotus 19.6 against the 18.2 reference.

Member names are not used for matching: methods are matched by JVM signature
(parameter types and return type, with our side mapped to Yarn names) and fields
by type, so a member this project failed to rename cannot be mistaken for a
version change.  Bodies of same-signature methods are then paired by a fingerprint
that only depends on API calls, string literals and control flow.
"""
import collections
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from match_members import scan_class  # noqa: E402
from match2 import parse_desc  # noqa: E402

MINE = os.path.join(BASE, "decompiled")
REF = os.path.join(BASE, "ref182/src/main/java")

STR_RE = re.compile(r'"(?:[^"\\]|\\.)*"')
CALL_RE = re.compile(r"\.\s*([A-Za-z_$][\w$]*)\s*\(")
KEYWORDS = ("if", "for", "while", "switch", "case", "try", "catch", "return", "throw", "new")


def strip_noise(b):
    b = re.sub(r"//[^\n]*", " ", b)
    return re.sub(r"/\*.*?\*/", " ", b, flags=re.S)


def fp(body):
    body = strip_noise(body)
    strings = frozenset(STR_RE.findall(body))
    calls = frozenset(CALL_RE.findall(body))
    flow = tuple(sum(1 for _ in re.finditer(r"(?<![\w$])%s(?![\w$])" % k, body)) for k in KEYWORDS)
    return strings, calls, flow


def fp_sim(a, b):
    score = 0.0
    for w, (x, y) in zip((3.0, 4.0, 2.0), ((a[0], b[0]), (a[1], b[1]), (a[2], b[2]))):
        if isinstance(x, frozenset):
            u = len(x | y)
            if u:
                score += w * len(x & y) / u
        else:
            score += w if x == y else 0.0
    return score


def collect(root):
    out = {}
    for r, _, files in os.walk(root):
        for f in files:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(r, f), root)
                out[rel[:-5].replace(os.sep, ".")] = os.path.join(r, f)
    return out


def load(path, descs=None):
    text = open(path, encoding="utf-8", errors="replace").read()
    short = os.path.basename(path)[:-5].split("$")[0]
    ms, fs, _ = scan_class(text, short)
    methods = []
    for m in ms:
        if m["name"] in ("<init>", "<clinit>"):
            continue
        methods.append(((tuple(m["params"]), m["ret"]), m["body"]))
    return methods, [f["type"] for f in fs], text


def load_mine(path, report):
    """our side uses the bytecode report, so signatures are exact"""
    c = report[path]
    methods = []
    for m in c["methods"]:
        if m["name"] in ("<init>", "<clinit>"):
            continue
        p, r = parse_desc(m["desc"])
        methods.append(((tuple(p), r), m["name"] + m["desc"]))
    return methods, None, None


def main():
    import json
    report = {}
    for c in json.load(open(os.path.join(BASE, "report_dec.json"))):
        report[c["name"]] = c

    classmap = {}
    for line in open(os.path.join(BASE, "classmap.tsv"), encoding="utf-8"):
        a, b = line.rstrip("\n").split("\t")
        classmap[a] = b

    mine_all, ref_all = collect(MINE), collect(REF)
    mine = {k: v for k, v in mine_all.items() if "$" not in k}
    added = sorted(set(mine) - set(ref_all))
    removed = sorted(set(ref_all) - set(mine))
    common = sorted(set(mine) & set(ref_all))

    T = collections.Counter()
    per = []
    s_add, s_del = [], []
    SET = re.compile(r'\.name\("([^"]*)"\)')

    # body lookup for our side: map (sig, index) -> body from the decompiled source
    for key in common:
        obf = next((o for o, m in classmap.items() if m == key.replace(".", "/")), None)
        m_methods, _, m_text = load(mine[key])
        r_methods, r_fields, r_text = load(ref_all[key])
        m_bodies = collections.defaultdict(list)
        for sig, body in m_methods:
            m_bodies[sig].append(body)
        r_bodies = collections.defaultdict(list)
        for sig, body in r_methods:
            r_bodies[sig].append(body)

        sigs = set(m_bodies) | set(r_bodies)
        same = changed = new = gone = unclear = 0
        for sig in sigs:
            a, b = m_bodies.get(sig, []), r_bodies.get(sig, [])
            if len(a) > len(b):
                new += len(a) - len(b)
            elif len(b) > len(a):
                gone += len(b) - len(a)
            if len(a) == 1 and len(b) == 1:
                # unambiguous pairing: exactly one method with this signature on
                # both sides, so the comparison cannot mismatch overloads
                if fp(a[0]) == fp(b[0]):
                    same += 1
                else:
                    changed += 1
            elif len(a) == len(b):
                unclear += len(a)
            # unequal sizes already accounted for as new/gone above
        our_types = collections.Counter(parse_desc("()" + f["desc"])[1] for f in report[obf]["fields"]) if obf else collections.Counter()
        ref_types = collections.Counter(r_fields)
        T["f_new"] += sum((our_types - ref_types).values())
        T["f_del"] += sum((ref_types - our_types).values())
        ms, rs = set(SET.findall(m_text)), set(SET.findall(r_text))
        for s in sorted(ms - rs):
            s_add.append((key.rsplit(".", 1)[-1], s))
        for s in sorted(rs - ms):
            s_del.append((key.rsplit(".", 1)[-1], s))
        T["m_new"] += new
        T["m_del"] += gone
        T["m_changed"] += changed
        T["m_same"] += same
        T["m_unclear"] += unclear
        w = new + gone + changed
        if w:
            per.append((w, key.rsplit(".", 1)[-1], new, gone, changed, same))
    per.sort(reverse=True)

    L = ["# Lotus 19.6 vs 18.2 — 结构对比", "",
         "匹配方式不依赖名字：方法按 **JVM 签名（参数类型 + 返回类型，19.6 侧已映射到 Yarn 名）**",
         "分组，同签名内再按「调用的方法名集合 + 字符串常量集合 + 控制流计数」配对；",
         "字段按类型比对。因此本报告里我们自身没还原出来的名字不会被误判成版本改动。", "",
         "## 总览", "",
         "| 项目 | 数量 |", "|---|---:|",
         "| 19.6 顶层类 | %d |" % len(mine),
         "| 18.2 顶层类 | %d |" % len(ref_all),
         "| **新增类** | **%d** |" % len(added),
         "| **删除类** | **%d** |" % len(removed),
         "| 共有类 | %d |" % len(common), "",
         "| 新增方法（按签名） | %d |" % T["m_new"],
         "| 删除方法（按签名） | %d |" % T["m_del"],
         "| 同签名方法中 逻辑改动（可无歧义配对） | %d |" % T["m_changed"],
         "| 同签名方法中 未变（可无歧义配对） | %d |" % T["m_same"],
         "| 同签名 1:1 无法区分（重载） | %d |" % T["m_unclear"], "",
         "| 字段 新增（按类型） | %d |" % T["f_new"],
         "| 字段 删除（按类型） | %d |" % T["f_del"], "",
         "| 设置项 新增 | %d |" % len(s_add),
         "| 设置项 删除 | %d |" % len(s_del), ""]
    if added:
        L += ["## 新增类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in added] + [""]
    if removed:
        L += ["## 删除类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in removed] + [""]
    L += ["## 改动排行", "", "| 类 | 新增方法 | 删除方法 | 改动方法 | 未变 |", "|---|---:|---:|---:|---:|"]
    for w, s, n, g, c, sa in per:
        L.append("| `%s` | %d | %d | %d | %d |" % (s, n, g, c, sa))
    L.append("")
    if s_add or s_del:
        L += ["## 功能变化（模块设置项）", ""]
        by = collections.defaultdict(lambda: ([], []))
        for c, s in s_del:
            by[c][0].append(s)
        for c, s in s_add:
            by[c][1].append(s)
        for c in sorted(by):
            rem, add = by[c]
            L.append("### `%s`" % c)
            L += ["* 删除 `%s`" % s for s in rem]
            L += ["* 新增 `%s`" % s for s in add]
            L.append("")
    out = os.path.join(BASE, "VERSION-DIFF.md")
    open(out, "w", encoding="utf-8").write("\n".join(L) + "\n")
    print("classes +%d -%d common=%d" % (len(added), len(removed), len(common)))
    print("methods new=%d del=%d changed=%d same=%d" % (T["m_new"], T["m_del"], T["m_changed"], T["m_same"]))
    print("settings +%d -%d" % (len(s_add), len(s_del)))
    print("changed classes:", len(per), "-> wrote", out)


if __name__ == "__main__":
    main()
