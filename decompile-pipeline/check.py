#!/usr/bin/env python3
"""Sanity checks over the produced source tree."""
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(BASE, "decompiled")

TYPE_RE = re.compile(r"^\s*(?:public|final|abstract|sealed|non-sealed|\s)*"
                     r"(class|interface|enum|record|@interface)\s+([\w$]+)", re.M)


def strip_noise(text):
    out, i = [], 0
    while i < len(text):
        c = text[i]
        if c == '"':
            i += 1
            while i < len(text) and text[i] != '"':
                i += 2 if text[i] == "\\" else 1
            i += 1
            out.append('""')
            continue
        if c == "'":
            i += 1
            while i < len(text) and text[i] != "'":
                i += 2 if text[i] == "\\" else 1
            i += 1
            out.append("''")
            continue
        if text.startswith("//", i):
            j = text.find("\n", i)
            i = len(text) if j < 0 else j
            continue
        if text.startswith("/*", i):
            j = text.find("*/", i)
            i = len(text) if j < 0 else j + 2
            continue
        out.append(c)
        i += 1
    return "".join(out)


def main():
    problems = 0
    files = 0
    leftovers = []
    for root, _, names in os.walk(ROOT):
        for name in names:
            if not name.endswith(".java"):
                continue
            files += 1
            path = os.path.join(root, name)
            raw = open(path, encoding="utf-8").read()
            text = strip_noise(raw)
            braces = text.count("{") - text.count("}")
            parens = text.count("(") - text.count(")")
            if braces or parens:
                print("UNBALANCED %-70s braces=%+d parens=%+d" % (path, braces, parens))
                problems += 1
            pkg = re.search(r"^package\s+([\w.]+);", text, re.M)
            rel = os.path.relpath(root, ROOT).replace(os.sep, ".")
            if pkg and pkg.group(1) != rel:
                print("PACKAGE    %-70s %s != %s" % (path, pkg.group(1), rel))
                problems += 1
            types = TYPE_RE.findall(text)
            toplevel = name[:-5]
            if not any(t[1] == toplevel for t in types):
                print("TYPE NAME  %-70s declares %s" % (path, [t[1] for t in types]))
                problems += 1
            for m in re.finditer(r"\b(class|field|method|comp)_\d+\b", text):
                leftovers.append((path, m.group(0)))
            for line in raw.splitlines():
                if line.startswith("import ") and line.count(".") < 1:
                    print("IMPORT     %-70s %s" % (path, line))
                    problems += 1

    print()
    print("files checked:      %d" % files)
    print("problems:           %d" % problems)
    print("intermediary names: %d" % len(leftovers))
    for p, t in leftovers[:15]:
        print("   ", p, t)


if __name__ == "__main__":
    main()
