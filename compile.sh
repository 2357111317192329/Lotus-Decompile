#!/usr/bin/env bash
# Compiles the whole tree and reports the errors, optionally only for one file.
# Usage: bash compile.sh [FileSimpleName]
cd "$(dirname "$0")"
CP="mc/yarn-widened.jar:$(ls yarnlibs/*.jar | tr '\n' ':')$(ls libs/*.jar | grep -vE 'meteor-client.jar|baritone.jar|litematica-|malilib-|fabric-api-base.jar|fabric-lifecycle-events-v1.jar' | tr '\n' ':')$(ls mc/libs/*.jar | tr '\n' ':')"
J=/usr/lib/jvm/java-21-openjdk/bin/javac
OUT=$(mktemp -d)
$J -proc:none -nowarn -encoding UTF-8 -d "$OUT" -cp "$CP" $(find decompiled -name '*.java') 2> /tmp/javac.$$.log
echo "TOTAL ERRORS: $(grep -c '错误:\|error:' /tmp/javac.$$.log)"
if [ -n "${1:-}" ]; then
  grep -B1 -A4 "$1" /tmp/javac.$$.log | head -60
else
  grep -oE '^decompiled/[^:]+' /tmp/javac.$$.log | sort | uniq -c | sort -rn
fi
rm -rf "$OUT" /tmp/javac.$$.log
