#!/usr/bin/env bash
# Lotus 19.6 decompilation pipeline.
#   stage A: decrypt string literals, recover class names and string-derived member names
#   stage B: decompile a "base" tree (class names + settings/enums/records restored)
#   stage C: align the remaining members with the Lotus-Decompile reference sources
#   stage D: final remap + decompile + Yarn names
set -euo pipefail
cd "$(dirname "$0")"

JAVA=/usr/lib/jvm/java-21-openjdk/bin/java
CP=tools/asm.jar:tools/asm-tree.jar:tools/asm-commons.jar
SRC_JAR=${SRC_JAR:-../xiaohe66-meteor-lotus-19.6-1.21.11.jar}
OUT=${OUT:-decompiled}
EXT=$(ls libs/*.jar | sed 's/^/-e=/' | tr '\n' ' ')
DEOBF_ARGS="-dgs=1 -jrt=1 -rsy=1 -hdc=0 -lit=1 -asc=0 -log=WARN"

decompile() { # $1 = input jar, $2 = output dir
    rm -rf decompiled-1 decompiled-2
    mkdir -p decompiled-1
    $JAVA -Xmx3G -jar tools/vineflower.jar $DEOBF_ARGS $EXT "$1" decompiled-1 2>&1 | grep -v 'processed twice' || true
    python3 foldenums.py
    python3 yarnmap.py
    python3 fixparams.py
    rm -rf "$2"
    mv decompiled-2 "$2"
}

echo "[A1] decrypting obfuscated string literals"
$JAVA -cp "$CP" tools/DecryptJar.java "$SRC_JAR" lotus-decrypted.jar strings.tsv >/dev/null
echo "[A2] analysing decrypted classes"
$JAVA -cp "$CP" tools/Analyze.java lotus-decrypted.jar report_dec.json >/dev/null
echo "[A3] class name map"
python3 gen_classmap.py
echo "[A4] string-derived member map"
python3 gen_membermap.py

echo "[B] base decompilation"
python3 merge_maps.py membermap.tsv
$JAVA -cp "$CP" tools/RemapJar.java lotus-decrypted.jar lotus-base.jar classmap.tsv membermap_all.tsv
decompile lotus-base.jar decompiled-base

echo "[C] reference alignment"
python3 align.py

echo "[D] final decompilation"
python3 merge_maps.py
$JAVA -cp "$CP" tools/AddRecord.java lotus-decrypted.jar lotus-record.jar
if [ -s parammap.tsv ]; then
    $JAVA -cp "$CP" tools/AddParams.java lotus-record.jar lotus-params.jar parammap.tsv
else
    cp lotus-record.jar lotus-params.jar
fi
$JAVA -cp "$CP" tools/RemapJar.java lotus-params.jar lotus-renamed.jar classmap.tsv membermap_all.tsv
# re-attach the nesting that the obfuscator flattened, so private access between an
# outer class and its members is legal Java again
$JAVA -cp "$CP" tools/AddInnerClasses.java lotus-renamed.jar lotus-final.jar
decompile lotus-final.jar "$OUT"

# the decompiler output still needs a handful of manual repairs (missing generic
# arguments, colliding lambda parameters) before it compiles; they are kept as a patch
if [ -s compile-fixes.patch ]; then
    (cd "$OUT" && patch -p1 -s --no-backup-if-mismatch < ../compile-fixes.patch) && echo "compile fixes applied"
fi

echo "done -> $OUT"
