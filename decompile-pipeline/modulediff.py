#!/usr/bin/env python3
"""Extracts the Meteor module registry (module name, description, class) from a tree
and diffs two trees.  Module names are string literals, so they are authoritative.

Usage: python3 modulediff.py <ours-root> <ref-root>
"""
import os
import re
import sys

SUPER_RE = re.compile(r'super\(\s*(?:Const\.\w+\s*,\s*)?Category\.\w+\s*,\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"', re.S)
SUPER_RE2 = re.compile(r'super\(\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"', re.S)
CAT_RE = re.compile(r'Category\.(\w+)')


def modules(root):
    out = {}
    for r, _, files in os.walk(root):
        for f in files:
            if not f.endswith(".java"):
                continue
            p = os.path.join(r, f)
            text = open(p, encoding="utf-8", errors="replace").read()
            m = SUPER_RE.search(text) or SUPER_RE2.search(text)
            if not m:
                continue
            cat = CAT_RE.search(text)
            out[f[:-5]] = (m.group(1), m.group(2), cat.group(1) if cat else "?")
    return out


def main():
    ours = modules(sys.argv[1])
    ref = modules(sys.argv[2])
    print("ours modules: %d   ref modules: %d" % (len(ours), len(ref)))
    added = sorted(set(ours) - set(ref))
    removed = sorted(set(ref) - set(ours))
    common = sorted(set(ours) & set(ref))

    print("\n== 19.6 新增模块 ==")
    for c in added:
        print("   %-32s %-14s %s" % (c, ours[c][2], ours[c][0]))
    print("\n== 19.6 删除模块 ==")
    for c in removed:
        print("   %-32s %-14s %s" % (c, ref[c][2], ref[c][0]))
    print("\n== 模块名变化（功能改名 / 前缀字母）==")
    n = 0
    for c in common:
        if ours[c][0] != ref[c][0]:
            n += 1
            print("   %-30s %-22s -> %s" % (c, ref[c][0], ours[c][0]))
    print("   共 %d 个模块名称发生变化" % n)
    print("\n== 描述变化 ==")
    for c in common:
        if ours[c][1] != ref[c][1]:
            print("   %-30s\n      18.2: %s\n      19.6: %s" % (c, ref[c][1][:90], ours[c][1][:90]))


if __name__ == "__main__":
    main()
