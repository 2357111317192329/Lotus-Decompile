#!/usr/bin/env python3
"""Folds flattened enum constant bodies back into their enum.

ProGuard turned `enum E { A { ... }, B { ... } }` into three top level classes
`E`, `E$1`, `E$2`.  `E$1`/`E$2` are printed by the decompiler as enums without any
constant, which is not valid Java, and they cannot be written as `class E$1 extends E`
either because extending an enum is illegal.  They are therefore merged back into the
enum as constant bodies.

Runs after decompilation, before the Yarn renaming pass.
"""
import os
import re
import sys

BASE = os.path.dirname(os.path.abspath(__file__))


def find_enum_body_files(root):
    out = []
    for r, _, files in os.walk(root):
        for f in files:
            m = re.fullmatch(r"(\w+)\$(\d+)\.java", f)
            if not m:
                continue
            path = os.path.join(r, f)
            text = open(path, encoding="utf-8").read()
            if re.search(r"^enum\s", text, re.M) and not re.search(r"^\s{3}\w+\s*[,;(]", text, re.M):
                out.append((r, m.group(1), int(m.group(2)), path))
    return out


def body_of(text):
    """the members of the flattened enum body class, without the class wrapper"""
    i = text.index("{")
    depth, j = 0, i
    while j < len(text):
        if text[j] == "{":
            depth += 1
        elif text[j] == "}":
            depth -= 1
            if depth == 0:
                break
        j += 1
    inner = text[i + 1:j]
    # drop the implicit constructor the decompiler printed
    inner = re.sub(r"\n\s*\w+\$?\d*\(\)\s*\{\s*\}\n", "\n", inner)
    return inner.strip("\n")


def main():
    root = os.path.join(BASE, "decompiled-1")
    merged = 0
    for r, enum, idx, path in find_enum_body_files(root):
        enum_path = os.path.join(r, enum + ".java")
        if not os.path.exists(enum_path):
            continue
        text = open(enum_path, encoding="utf-8").read()
        # constant declarations: `a,` / `b;` right after the enum header
        m = re.search(r"(enum\s+%s\s*\{)(.*?)(;|\n\s*\n)" % re.escape(enum), text, re.S)
        if not m:
            continue
        consts = [c.strip() for c in re.split(r",", m.group(2)) if c.strip()]
        if idx > len(consts):
            continue
        target = consts[idx - 1]
        inner = body_of(open(path, encoding="utf-8").read())
        inner = "\n".join("   " + line if line.strip() else line for line in inner.splitlines())
        # replace the constant with itself plus its body
        new_const = "%s {\n%s\n   }" % (target, inner)
        start = m.start(2) + m.group(2).index(target)
        text = text[:start] + new_const + text[start + len(target):]
        open(enum_path, "w", encoding="utf-8").write(text)
        os.remove(path)
        merged += 1
        print("merged %s$%d into %s" % (enum, idx, enum))
    print("enum constant bodies merged:", merged)


if __name__ == "__main__":
    main()
