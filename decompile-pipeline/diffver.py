#!/usr/bin/env python3
"""Compares the restored Lotus 19.6 sources with the restored 18.2 reference.

Both sides are decompiler output of the same Minecraft version with the same Yarn
mappings and restored names, but the reference was also hand-polished (local names,
casts, formatting), so a text diff is mostly noise.  Method bodies are therefore
compared with a *fingerprint*: the set of string literals, the set of called method
names, the set of accessed fields and the control-flow statement counts.  Two bodies
are considered unchanged when all four match.
"""
import collections
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, BASE)
from match_members import scan_class  # noqa: E402

MINE = os.path.join(BASE, "decompiled")
REF = os.path.join(BASE, "ref182/src/main/java")

STR_RE = re.compile(r'"(?:[^"\\]|\\.)*"')
CALL_RE = re.compile(r"\.\s*([A-Za-z_$][\w$]*)\s*\(")
FIELD_RE = re.compile(r"\bthis\.([A-Za-z_$][\w$]*)")
KEYWORDS = ("if", "for", "while", "switch", "case", "try", "catch", "return", "throw", "new")


def strip_noise(body):
    body = re.sub(r"//[^\n]*", " ", body)
    body = re.sub(r"/\*.*?\*/", " ", body, flags=re.S)
    return body


def fingerprint(body, field_names):
    body = strip_noise(body)
    strings = frozenset(STR_RE.findall(body))
    calls = frozenset(CALL_RE.findall(body))
    fields = tuple(sorted((n, len(re.findall(r"(?<![\w$.])%s(?![\w$])" % re.escape(n), body)))
                          for n in field_names))
    fields = tuple(x for x in fields if x[1])
    flow = tuple(sum(1 for _ in re.finditer(r"(?<![\w$])%s(?![\w$])" % k, body)) for k in KEYWORDS)
    return strings, calls, fields, flow


def same_body(a, b, field_names):
    fa, fb = fingerprint(a, field_names), fingerprint(b, field_names)
    if fa == fb:
        return "same"
    sa = set(fa[1]) | {n for n, _ in fa[2]}
    sb = set(fb[1]) | {n for n, _ in fb[2]}
    if fa[3] == fb[3] and fa[0] == fb[0] and sa and sb and len(sa & sb) / len(sa | sb) > 0.9:
        return "minor"
    return "changed"


def collect(root):
    out = {}
    for r, _, files in os.walk(root):
        for f in files:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(r, f), root)
                out[rel[:-5].replace(os.sep, ".")] = os.path.join(r, f)
    return out


def members(path):
    text = open(path, encoding="utf-8", errors="replace").read()
    short = os.path.basename(path)[:-5].split("$")[0]
    ms, fs, _ = scan_class(text, short)
    methods = {}
    for m in ms:
        if m["name"] not in ("<init>", "<clinit>"):
            methods[(m["name"], tuple(m["params"]))] = m
    return methods, {f["name"]: f for f in fs}, text


SETTING_RE = re.compile(r'\.name\("([^"]*)"\)')


def main():
    mine_all, ref_all = collect(MINE), collect(REF)
    mine = {k: v for k, v in mine_all.items() if "$" not in k}

    added = sorted(set(mine) - set(ref_all))
    removed = sorted(set(ref_all) - set(mine))
    common = sorted(set(mine) & set(ref_all))

    totals = collections.Counter()
    per_class = []
    set_add, set_del = [], []

    for key in common:
        mm, mf, mt = members(mine[key])
        rm, rf, rt = members(ref_all[key])
        short = key.rsplit(".", 1)[-1]

        m_by_name = collections.defaultdict(set)
        for (n, p) in mm:
            m_by_name[n].add(p)
        r_by_name = collections.defaultdict(set)
        for (n, p) in rm:
            r_by_name[n].add(p)

        new_m = [n for n in m_by_name if n not in r_by_name]
        del_m = [n for n in r_by_name if n not in m_by_name]
        sig_m = [n for n in m_by_name if n in r_by_name and m_by_name[n] != r_by_name[n]]
        both = [n for n in m_by_name if n in r_by_name and m_by_name[n] == r_by_name[n]]

        field_names = set(mf) | set(rf)
        same = minor = changed = 0
        for n in both:
            p = next(iter(m_by_name[n]))
            kind = same_body(mm[(n, p)]["body"], rm[(n, p)]["body"], field_names)
            if kind == "same":
                same += 1
            elif kind == "minor":
                minor += 1
            else:
                changed += 1

        f_new = sorted(set(mf) - set(rf))
        f_del = sorted(set(rf) - set(mf))
        f_sig = [k for k in set(mf) & set(rf)
                 if strip_noise(mf[k].get("raw", "")).split("=")[0].strip()
                 != strip_noise(rf[k].get("raw", "")).split("=")[0].strip()]

        ms, rs = set(SETTING_RE.findall(mt)), set(SETTING_RE.findall(rt))
        for s in sorted(ms - rs):
            set_add.append((short, s))
        for s in sorted(rs - ms):
            set_del.append((short, s))

        totals["m_new"] += len(new_m)
        totals["m_del"] += len(del_m)
        totals["m_sig"] += len(sig_m)
        totals["m_changed"] += changed
        totals["m_minor"] += minor
        totals["m_same"] += same
        totals["f_new"] += len(f_new)
        totals["f_del"] += len(f_del)
        totals["f_sig"] += len(f_sig)

        weight = len(new_m) + len(del_m) + len(sig_m) + changed + len(f_new) + len(f_del) + len(f_sig)
        if weight:
            per_class.append((weight, short, len(new_m), len(del_m), len(sig_m), changed, minor,
                              same, len(f_new), len(f_del), len(f_sig), f_new + f_del))

    per_class.sort(reverse=True)

    L = []
    L += ["# Lotus 19.6 vs 18.2 — 实际改动对比", "",
          "两边都是同一 Minecraft 版本（1.21.11）、同一 Yarn 映射、且已还原命名的反编译产物。",
          "参考实现被作者手工整理过（局部变量名、强制转换、排版），所以文本 diff 噪声很大。",
          "本报告的方法体比对采用**指纹判据**：字符串常量集合、被调用方法名集合、",
          "被访问字段集合、以及控制流语句计数；四项完全一致才判定为「未变」。", "",
          "## 总览", "",
          "| 项目 | 数量 |", "|---|---:|",
          "| 19.6 顶层类 | %d |" % len(mine),
          "| 18.2 顶层类 | %d |" % len(ref_all),
          "| **19.6 新增类** | **%d** |" % len(added),
          "| **19.6 删除类** | **%d** |" % len(removed),
          "| 共有类 | %d |" % len(common), "",
          "| 方法 新增 | %d |" % totals["m_new"],
          "| 方法 删除 | %d |" % totals["m_del"],
          "| 方法 签名变更 | %d |" % totals["m_sig"],
          "| 方法 逻辑改动 | %d |" % totals["m_changed"],
          "| 方法 仅命名/转换差异 | %d |" % totals["m_minor"],
          "| 方法 完全未变 | %d |" % totals["m_same"],
          "| 字段 新增 | %d |" % totals["f_new"],
          "| 字段 删除 | %d |" % totals["f_del"],
          "| 字段 类型/修饰变更 | %d |" % totals["f_sig"], "",
          "| 模块设置项 新增 | %d |" % len(set_add),
          "| 模块设置项 删除 | %d |" % len(set_del), ""]

    if added:
        L += ["## 19.6 新增的类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in added] + [""]
    if removed:
        L += ["## 19.6 删除的类", ""] + ["* `%s`" % a.rsplit(".", 1)[-1] for a in removed] + [""]

    L += ["## 改动量排序", "",
          "| 类 | 新增方法 | 删除方法 | 签名变更 | 逻辑改动 | 仅命名差异 | 未变 | 新增字段 | 删除字段 |",
          "|---|---:|---:|---:|---:|---:|---:|---:|---:|"]
    for w, s, mn, md, sg, ch, mi, sa, fn, fd, fs, _ in per_class:
        L.append("| `%s` | %d | %d | %d | %d | %d | %d | %d | %d |" % (s, mn, md, sg, ch, mi, sa, fn, fd))
    L.append("")

    if set_add or set_del:
        L += ["## 功能层面的变化（模块设置项）", ""]
        by = collections.defaultdict(lambda: ([], []))
        for c, s in set_del:
            by[c][0].append(s)
        for c, s in set_add:
            by[c][1].append(s)
        for c in sorted(by):
            rem, add = by[c]
            L.append("### `%s`" % c)
            L += ["* 删除 `%s`" % s for s in rem]
            L += ["* 新增 `%s`" % s for s in add]
            L.append("")

    L += ["## 新增/删除字段明细（按类）", ""]
    for w, s, mn, md, sg, ch, mi, sa, fn, fd, fs, names in per_class:
        if names:
            L.append("* `%s`: %s" % (s, ", ".join("`%s`" % n for n in names[:14])))
    L.append("")

    out = os.path.join(BASE, "VERSION-DIFF.md")
    open(out, "w", encoding="utf-8").write("\n".join(L) + "\n")

    print("classes  +%d -%d common=%d" % (len(added), len(removed), len(common)))
    print("methods  new=%d del=%d sig=%d changed=%d minor=%d same=%d"
          % (totals["m_new"], totals["m_del"], totals["m_sig"], totals["m_changed"],
             totals["m_minor"], totals["m_same"]))
    print("fields   new=%d del=%d sig=%d" % (totals["f_new"], totals["f_del"], totals["f_sig"]))
    print("settings new=%d del=%d" % (len(set_add), len(set_del)))
    print("classes with real changes:", len(per_class))
    print("wrote", out)


if __name__ == "__main__":
    main()
