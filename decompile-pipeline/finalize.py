#!/usr/bin/env python3
"""Assembles the final deliverable source tree."""
import json
import os
import shutil
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
DEST = os.path.abspath(os.path.join(BASE, "..", "lotus-19.6-decompiled"))

README = """# Lotus 19.6 (Minecraft 1.21.11) — decompiled source

Decompiled from `xiaohe66-meteor-lotus-19.6-1.21.11.jar`
(sha256 `614f072e...`, 406822 bytes) from scratch, using
[Lotus-Decompile](https://github.com/2357111317192329/Lotus-Decompile) as the
reference for class packages and member names.

## How the jar was processed

The released jar is obfuscated with ProGuard:

* class names were flattened to `a`, `b`, `aa`, `R`, ...
* field and method names were shortened, except for library overrides
* the `SourceFile` attribute was kept, which gives away the original file name of
  every class
* `InnerClasses` / `EnclosingMethod` / `Record` attributes were stripped
* string literals in 63 of the classes were enciphered with a per-string XOR key
  and decoded at run time by `com.xiaohe66.mc.meteor.lotus.b.a(String, int)`

The pipeline therefore runs in four stages (`work/pipeline.sh`):

1. **String decryption** — every `Obfuscation.a("cipher", key)` call site in the
   bytecode is located with ASM, the literal is decrypted (`c = c ^ key`) and
   substituted back into the class file. 934 distinct strings are recovered,
   including all setting names.
2. **Name restoration** — the original class names come from the `SourceFile`
   attribute; packages come from the reference project. Members are renamed at
   the bytecode level from three sources:
   * setting names (`Setting.Builder.name("...")`) and enum constant names
     (recovered from `<clinit>`) and record component names (recovered from the
     `ObjectMethods` `toString` recipe, which survives even when the `Record`
     attribute does not), matched against the reference sources;
   * structural alignment against the reference sources for the same Minecraft
     version — parameter/return type signatures, ProGuard-preserved declaration
     order (LCS), and field/method cross-references;
   * per-class review by language-model agents for whatever is left.
3. **Decompilation** — Vineflower 1.12.0 with the Meteor Client, Fabric, Mixin,
   Gson, fastutil, JOML and LWJGL jars on the external-library path.
4. **Yarn renaming** — Minecraft intermediary names (`class_310`, `field_1724`,
   `method_1551`) are replaced with their Yarn names, and imports are synthesised.

## Layout

```
src/main/java/com/xiaohe66/mc/meteor/lotus/
  MeteorLotus.java          addon entry point
  BaritoneModules.java      module registration
  SchematicModules.java
  BaritoneSchematicModules.java
  bo/                       plain data holders
  event/                    custom event types
  mixin/                    mixins (never obfuscated)
  modules/                  Meteor modules
  modules/<feature>/        helper types of a feature
  util/                     utilities
src/main/resources/         fabric metadata and mixin config, copied verbatim
```

## Reading the code

* Class names, package structure and the vast majority of member names are the
  originals. Everything that is still a short name (`a`, `bb`, `foo$1`) could not
  be recovered with confidence.
* Class files whose `InnerClasses` attribute was stripped are decompiled as
  separate top-level files named `Outer$Inner.java`.
* Parameter names were not preserved by the obfuscator either. They were restored
  from the reference decompilation for the 417 methods whose counterpart could be
  matched exactly and are carried in the `MethodParameters` attribute; parameters
  of the remaining methods, and all local variables, still appear as `var1`, `var2`,
  ...
* Method bodies are otherwise complete and compile-shaped; Vineflower has only
  re-inserted explicit casts, `(Object)` casts and redundant parentheses.
"""


def main():
    if os.path.exists(DEST):
        shutil.rmtree(DEST)
    src = os.path.join(BASE, "decompiled")
    dst = os.path.join(DEST, "src/main/java")
    shutil.copytree(src, dst)

    # resources, taken verbatim from the jar
    res = os.path.join(DEST, "src/main/resources")
    os.makedirs(res, exist_ok=True)
    for name in ("fabric.mod.json", "Lotus.mixins.json", "Lotus.accesswidener", "dog.txt"):
        p = os.path.join(BASE, "jar", name)
        if os.path.exists(p):
            shutil.copy2(p, res)
    assets = os.path.join(DEST, "src/main/resources/assets/template")
    os.makedirs(assets, exist_ok=True)
    icon = os.path.join(BASE, "jar/assets/template/icon.png")
    if os.path.exists(icon):
        shutil.copy2(icon, assets)

    # name maps, useful on their own
    maps = os.path.join(DEST, "mappings")
    os.makedirs(maps, exist_ok=True)
    for name in ("classmap.tsv", "membermap.tsv", "membermap_auto.tsv", "membermap_llm.tsv"):
        p = os.path.join(BASE, name)
        if os.path.exists(p):
            shutil.copy2(p, maps)

    open(os.path.join(DEST, "README.md"), "w", encoding="utf-8").write(README)

    n = sum(1 for _, _, fs in os.walk(dst) for f in fs if f.endswith(".java"))
    print("deliverable:", DEST)
    print("java files:", n)


if __name__ == "__main__":
    main()
