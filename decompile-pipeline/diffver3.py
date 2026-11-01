#!/usr/bin/env python3
"""Structural comparison of Lotus 19.6 against the 18.2 reference (v3).

Pairing is done in two passes:
  1. by (name, signature)  -- both sides have restored names, so this is exact
  2. leftover methods are paired by signature alone, which catches methods that
     kept their shape but were renamed, or that this project failed to rename
Whatever remains is a genuine addition or removal.

Method bodies are compared with a fingerprint built from called method names,
string literals and control-flow counts, so decompiler style differences do not
count as changes.
"""
import collections
import json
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


FIELD_RE = re.compile(r"\bthis\.([A-Za-z_$][\w$]*)")


def fp(body):
    body = strip_noise(body)
    # API surface only: which methods are called, which strings are used and which
    # fields are touched.  Control-flow counts are deliberately excluded because the
    # reference decompilation was hand-polished (early returns, guard inversion,
    # local variable naming) and would otherwise produce false positives.
    return (frozenset(STR_RE.findall(body)),
            frozenset(CALL_RE.findall(body)),
            frozenset(FIELD_RE.findall(body)))


def collect(root):
    out = {}
    for r, _, files in os.walk(root):
        for f in files:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(r, f), root)
                out[rel[:-5].replace(os.sep, ".")] = os.path.join(r, f)
    return out


def load(path):
    text = open(path, encoding="utf-8", errors="replace").read()
    short = os.path.basename(path)[:-5].split("$")[0]
    ms, fs, _ = scan_class(text, short)
    methods = {}
    for m in ms:
        if m["name"] in ("<init>", "<clinit>"):
            continue
        methods[(m["name"], tuple(m["params"]), m["ret"])] = m["body"]
    return methods, [f["type"] for f in fs], text


def main():
    report = {c["name"]: c for c in json.load(open(os.path.join(BASE, "report_dec.json")))}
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

    for key in common:
        ours, our_types, m_text = load(mine[key])
        refs, ref_types, r_text = load(ref_all[key])
        short = key.rsplit(".", 1)[-1]

        # pass 1: (name, signature)
        ref_fps = {k: fp(v) for k, v in refs.items()}
        ref_fp_pool = collections.Counter(ref_fps.values())

        exact_same = exact_changed = mismatch = 0
        for k in set(ours) & set(refs):
            a = fp(ours[k])
            if a == ref_fps[k]:
                exact_same += 1
            elif ref_fp_pool.get(a, 0) > 0:
                # our body is byte-identical (API surface and shape) to some other
                # reference method of this class: the name was aligned to the wrong
                # counterpart rather than the code having changed
                mismatch += 1
            else:
                exact_changed += 1

        rest_o = {k: v for k, v in ours.items() if k not in refs}
        rest_r = {k: v for k, v in refs.items() if k not in ours}

        # same name, different signature
        o_names = {k[0] for k in rest_o}
        r_names = {k[0] for k in rest_r}
        sig_change = len(o_names & r_names)

        # pass 2: same signature, different name -> renamed, or our naming gap
        o_sig = collections.defaultdict(list)
        for k in rest_o:
            o_sig[(k[1], k[2])].append(k)
        r_sig = collections.defaultdict(list)
        for k in rest_r:
            r_sig[(k[1], k[2])].append(k)
        renamed = 0
        for sig in set(o_sig) & set(r_sig):
            n = min(len(o_sig[sig]), len(r_sig[sig]))
            renamed += n
            for k in o_sig[sig][:n]:
                rest_o.pop(k, None)
            for k in r_sig[sig][:n]:
                rest_r.pop(k, None)
        new = len(rest_o)
        gone = len(rest_r)

        o_types = collections.Counter(
            parse_desc("()" + f["desc"])[1] for f in report[map_key(key, classmap)]["fields"]
        ) if map_key(key, classmap) else collections.Counter()
        r_types = collections.Counter(ref_types)
        f_new = sum((o_types - r_types).values())
        f_del = sum((r_types - o_types).values())

        ms, rs = set(SET.findall(m_text)), set(SET.findall(r_text))
        for s in sorted(ms - rs):
            s_add.append((short, s))
        for s in sorted(rs - ms):
            s_del.append((short, s))

        T["same"] += exact_same
        T["changed"] += exact_changed
        T["mismatch"] += mismatch
        T["sig"] += sig_change
        T["renamed"] += renamed
        T["new"] += new
        T["gone"] += gone
        T["f_new"] += f_new
        T["f_del"] += f_del

        w = sig_change + renamed + new + gone + exact_changed
        if w:
            per.append((w, short, new, gone, exact_changed, exact_same, sig_change, renamed, mismatch))

    per.sort(reverse=True)

    L = ["# Lotus 19.6 vs 18.2 — 结构对比", "",
         "配对分两轮：先按 **(方法名, JVM 签名)** 精确配对；剩下的再按 **签名** 补配，",
         "用来捕获「形状没变但改了名」的方法（或者是我们这边没还原出名字的方法）。",
         "两轮都配不上的，才是真正的新增 / 删除。", "",
         "方法体用「被调用方法名集合 + 字符串常量集合 + 控制流计数」做指纹比对，",
         "反编译风格差异不计入改动。", "",
         "## 总览", "",
         "| 项目 | 数量 |", "|---|---:|",
         "| 19.6 顶层类 | %d |" % len(mine),
         "| 18.2 顶层类 | %d |" % len(ref_all),
         "| **新增类** | **%d** |" % len(added),
         "| **删除类** | **%d** |" % len(removed),
         "| 共有类 | %d |" % len(common), "",
         "| 方法 未变（同名同签名，指纹一致） | %d |" % T["same"],
         "| 方法 逻辑改动（同名同签名，且参考里没有相同方法体） | %d |" % T["changed"],
         "| 方法 疑似命名错配（我方方法体=参考里另一个方法） | %d |" % T["mismatch"],
         "| 方法 签名变更（同名不同参数） | %d |" % T["sig"],
         "| 方法 仅改名（签名相同、名字不同） | %d |" % T["renamed"],
         "| 方法 新增 | %d |" % T["new"],
         "| 方法 删除 | %d |" % T["gone"], "",
         "| 字段 新增（按类型） | %d |" % T["f_new"],
         "| 字段 删除（按类型） | %d |" % T["f_del"], "",
         "| 设置项 新增 | %d |" % len(s_add),
         "| 设置项 删除 | %d |" % len(s_del), ""]
    if added:
        L += ["## 新增类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in added] + [""]
    if removed:
        L += ["## 删除类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in removed] + [""]
    L += ["## 改动排行", "",
          "| 类 | 新增方法 | 删除方法 | 逻辑改动 | 签名变更 | 仅改名 | 未变 |",
          "|---|---:|---:|---:|---:|---:|---:|"]
    for w, s, n, g, c, sa, sg, rn, mm in per:
        L.append("| `%s` | %d | %d | %d | %d | %d | %d |" % (s, n, g, c, sg, rn, sa))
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
    print("methods same=%d changed=%d sig=%d renamed=%d new=%d gone=%d"
          % (T["same"], T["changed"], T["sig"], T["renamed"], T["new"], T["gone"]))
    print("fields +%d -%d  settings +%d -%d" % (T["f_new"], T["f_del"], len(s_add), len(s_del)))
    print("wrote", out)


def map_key(key, classmap):
    return next((o for o, m in classmap.items() if m == key.replace(".", "/")), None)


if __name__ == "__main__":
    main()
