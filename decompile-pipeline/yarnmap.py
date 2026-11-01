#!/usr/bin/env python3
"""Rewrites decompiled Lotus sources from Minecraft intermediary names to Yarn names.

Handles the two shapes Vineflower emits:
    import net.minecraft.class_239.class_240;      (nested class import)
    net.minecraft.class_1792                       (fully qualified use)
and turns them into ordinary Yarn imports plus Outer.Inner references.
"""
import collections
import json
import os
import re

BASE = os.path.dirname(os.path.abspath(__file__))


def load_yarn():
    yarn = json.load(open(os.path.join(BASE, "yarn.json")))
    cls = dict(yarn["cls"])
    fld, mth = {}, {}
    for k, v in yarn["fld"].items():
        o, n = k.split("|")
        fld[(o, n)] = v
    for k, v in yarn["mth"].items():
        o, n, d = k.split("|", 2)
        mth[(o, n, d)] = v
    return cls, fld, mth


CLS, FLD, MTH = load_yarn()
FLD_GLOBAL = collections.defaultdict(set)
for (_, n), v in FLD.items():
    FLD_GLOBAL[n].add(v)
MTH_GLOBAL = collections.defaultdict(set)
for (_, n, _), v in MTH.items():
    MTH_GLOBAL[n].add(v)

DESC_RE = re.compile(r"Lnet/minecraft/(class_\d+(?:\$class_\d+)*);")
QUAL_RE = re.compile(r"\bnet\.minecraft((?:\.class_\d+)+)")
BARE_RE = re.compile(r"(?<![\w.$])class_(\d+)\b")
IMPORT_RE = re.compile(r"^import\s+([\w.$]+)\s*;\s*$", re.M)
PKG_RE = re.compile(r"^package\s+[\w.]+\s*;\s*$", re.M)
FLD_RE = re.compile(r"\b(?:field|comp)_\d+\b")
MTH_RE = re.compile(r"\b(?:method|comp)_\d+\b")


def outermost(fqn):
    pkg = fqn.rsplit("/", 1)[0] if "/" in fqn else ""
    last = fqn.rsplit("/", 1)[-1].split("$")[0]
    return (pkg + "/" + last) if pkg else last


def ref_text(named):
    return named.rsplit("/", 1)[-1].replace("$", ".")


class Rewriter:
    def __init__(self, path):
        self.text = open(path, encoding="utf-8").read()
        self.needed = {}
        self.bare = {}
        self.unresolved = []

    def parse_imports(self):
        kept = []
        for m in IMPORT_RE.finditer(self.text):
            name = m.group(1)
            if "class_" not in name:
                kept.append(m.group(0))
                continue
            chain = name.split(".")
            idx = next(i for i, p in enumerate(chain) if p.startswith("class_"))
            chain = chain[idx:]
            self.bare[chain[-1]] = "net/minecraft/" + "$".join(chain)
        body = IMPORT_RE.sub("", self.text)
        body = re.sub(r"\n{3,}", "\n\n", body)
        if kept:
            body = PKG_RE.sub(lambda m: m.group(0) + "\n" + "".join(x + "\n" for x in kept), body, count=1)
        self.text = body

    def need(self, named):
        out = outermost(named)
        self.needed.setdefault(out.rsplit("/", 1)[-1], set()).add(out.replace("/", "."))

    def render(self, named):
        self.need(named)
        return ref_text(named)

    def run(self):
        t = self.text
        t = DESC_RE.sub(lambda m: "L" + CLS.get("net/minecraft/" + m.group(1), m.group(1)) + ";", t)

        def qual(m):
            chain = m.group(1).lstrip(".").split(".")
            named = CLS.get("net/minecraft/" + "$".join(chain))
            if not named:
                self.unresolved.append("net/minecraft/" + "$".join(chain))
                return m.group(0)
            return self.render(named)

        t = QUAL_RE.sub(qual, t)

        def bare(m):
            cname = "class_" + m.group(1)
            named = CLS.get(self.bare.get(cname, "net/minecraft/" + cname))
            if not named:
                self.unresolved.append(cname)
                return m.group(0)
            return self.render(named)

        t = BARE_RE.sub(bare, t)

        # Intermediary ids are effectively globally unique, so the owner does not
        # need to be resolved. Matching the token alone also handles chained
        # accesses such as this.mc.field_1724.field_7512.
        def fld(m):
            cands = FLD_GLOBAL.get(m.group(0))
            if cands and len(cands) == 1:
                return next(iter(cands))
            self.unresolved.append(m.group(0))
            return m.group(0)

        def mth(m):
            cands = MTH_GLOBAL.get(m.group(0))
            if cands and len(cands) == 1:
                return next(iter(cands))
            self.unresolved.append(m.group(0))
            return m.group(0)

        t = FLD_RE.sub(fld, t)
        t = MTH_RE.sub(mth, t)

        imports = sorted({f for s in self.needed.values() if len(s) == 1 for f in s})
        if imports:
            block = "".join("import %s;\n" % i for i in imports)
            mm = PKG_RE.search(t)
            at = mm.end() + 1 if mm else 0
            t = t[:at] + block + t[at:]
        return t


def main():
    src = os.path.join(BASE, "decompiled-1")
    dst = os.path.join(BASE, "decompiled-2")
    counter = collections.Counter()
    n = 0
    for root, _, files in os.walk(src):
        for f in files:
            if not f.endswith(".java"):
                continue
            p = os.path.join(root, f)
            r = Rewriter(p)
            r.parse_imports()
            out = r.run()
            for u in r.unresolved:
                counter[u] += 1
            op = os.path.join(dst, os.path.relpath(p, src))
            os.makedirs(os.path.dirname(op), exist_ok=True)
            open(op, "w", encoding="utf-8").write(out)
            n += 1
    print("rewrote %d files" % n)
    print("unresolved:", len(counter))
    for k, v in counter.most_common(30):
        print("   %-45s %d" % (k, v))


if __name__ == "__main__":
    main()
