#!/usr/bin/env python3
"""Builds the obfuscated -> original class name mapping for the Lotus jar."""
import json
import os
import sys

PREFIX = "com/xiaohe66/mc/meteor/lotus/"
BASE = os.path.dirname(os.path.abspath(__file__))

# packages recovered from the Lotus-Decompile reference branches (18.2 and 26.1.2)
def load_ref(ref):
    base = os.path.join(BASE, ref, "src/main/java/com/xiaohe66/mc/meteor/lotus")
    out = {}
    for root, _, files in os.walk(base):
        for f in files:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(root, f), base)
                out[f[:-5]] = os.path.dirname(rel)
    return out


PKG = {}
PKG.update(load_ref("ref182"))
PKG.update(load_ref("refweb"))

# classes that no reference branch knows about
PKG.update({
    "BoxPreviewRenderer": "modules",
    "ContainerMarkStateManager": "modules",
    "PrinterBlockState": "modules/printer",
    "PrinterSorter": "modules/printer",
})

# classes whose source file is shared by several class files (obfuscated names flattened)
# map: obf simple name -> original fully qualified nested name
NESTED = {
    # ActivatedSpawnerDetector.java
    "R": "modules/ActivatedSpawnerDetector",
    "S": "modules/ActivatedSpawnerDetector$1",                       # anonymous Guava TypeToken
    "T": "modules/ActivatedSpawnerDetector$ActivatedSpawnerDetectorDirectionSwitchMap",
    # AutoCrafting.java
    "V": "modules/AutoCrafting",
    "W": "modules/AutoCrafting$FireworkSpeed",
    # BoxPreviewRenderer.java
    "aJ": "modules/BoxPreviewRenderer",
    "aK": "modules/BoxPreviewRenderer$PreviewEntry",
    "aL": "modules/BoxPreviewRenderer$EntryGrid",
    # ContainerMarkRenderer.java
    "aN": "modules/ContainerMarkRenderer",
    "aO": "modules/ContainerMarkRenderer$ContainerMarkRendererDirectionSwitchMap",
    # ElytraTakeoffEvent.java
    "t": "event/ElytraTakeoffEvent",
    "u": "event/ElytraTakeoffEvent$TakeoffResult",
    # Event.java
    "v": "event/Event",
    "w": "event/Event$Stage",
    # FontFix.java
    "M": "util/FontFix",
    "N": "util/FontFix$GlyphQuad",
    # HeBlockUtils.java
    "bj": "util/HeBlockUtils",
    "bk": "util/HeBlockUtils$HeBlockUtilsDirectionSwitchMap",
    # HePosUtils.java
    "bn": "util/HePosUtils",
    "bo": "util/HePosUtils$HePosUtilsDirectionSwitchMap",
    # I18nManager.java
    "O": "modules/i18n/I18nManager",
    "P": "modules/i18n/I18nManager$ModuleTranslationEntry",
    "Q": "modules/i18n/I18nManager$SettingTranslationEntry",
    # LotusHelper.java
    "am": "modules/LotusHelper",
    "an": "modules/LotusHelper$ServerIdMode",
    # MeteorLotus.java
    "MeteorLotus": "MeteorLotus",
    "a": "MeteorLotus$DelayedI18nRefreshTask",
    # PrinterSorter.java (enum with per-constant class bodies)
    "aT": "modules/printer/PrinterSorter",
    "aU": "modules/printer/PrinterSorter$1",
    "aV": "modules/printer/PrinterSorter$2",
    # RedstoneAssist.java
    "as": "modules/RedstoneAssist",
    "at": "modules/RedstoneAssist$RedstoneAssistDirectionSwitchMap",
    # ShulkerBoxReader.java
    "bu": "util/ShulkerBoxReader",
    "bv": "util/ShulkerBoxReader$1",                                 # inner iterator
    "bw": "util/ShulkerBoxReader$ShulkerEntry",
    # the string decryptor, source file stripped by the obfuscator
    "b": "util/Obfuscation",
}


def main():
    report = json.load(open(os.path.join(BASE, "report_dec.json")))
    rows = []
    for c in report:
        obf = c["name"][len(PREFIX):]
        if obf in NESTED:
            return_name = NESTED[obf]
        else:
            simple = (c["source"] or "")[:-5]
            if not simple:
                print("!! no name for", obf, file=sys.stderr)
                continue
            pkg = PKG.get(simple, "")
            return_name = (pkg + "/" + simple) if pkg else simple
        rows.append((PREFIX + obf, PREFIX + return_name))
    rows.sort()
    with open(os.path.join(BASE, "classmap.tsv"), "w", encoding="utf-8") as fh:
        for a, b in rows:
            fh.write(a + "\t" + b + "\n")
    print("wrote %d class mappings" % len(rows))
    seen = {}
    for a, b in rows:
        if b in seen:
            print("!! duplicate target:", b, seen[b], a, file=sys.stderr)
        seen[b] = a


if __name__ == "__main__":
    main()
