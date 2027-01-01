#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BASE="${STUDIO_NATIVE_BASE:-$ROOT}"
if [[ -n "${KOTLIN_TEST_JARS:-}" ]];then
  D="$(cd "$KOTLIN_TEST_JARS" && pwd)"
  OUT=$(mktemp -d)
  trap 'rm -rf "$OUT"' EXIT
else
  D=$(mktemp -d);OUT="$D"
  trap 'rm -rf "$D"' EXIT
  base=https://repo.maven.apache.org/maven2
  get(){ curl -fsSL --retry 2 "$base/$1/$2/$3/$2-$3.jar" -o "$D/$2-$3.jar"; }
  for a in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime kotlin-daemon-embeddable;do get org/jetbrains/kotlin "$a" 2.3.21;done
  get org/jetbrains/kotlin kotlin-reflect 1.6.10
  get org/jetbrains/kotlinx kotlinx-coroutines-core-jvm 1.8.0
  get org/json json 20250517
  get org/jetbrains annotations 26.0.2
fi
(cd "$D";sha256sum -c "$BASE/tests/mcp/maven-sha256.txt")
CP=$(awk '{print $2}' "$BASE/tests/mcp/maven-sha256.txt"|sed "s|^|$D/|"|paste -sd:)
REL=src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/templates
P="$BASE/$REL"
java -Xmx512m -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect \
  -classpath "$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/annotations-26.0.2.jar" -jvm-target 17 \
  -d "$OUT/starter-tests.jar" "$P/TemplateRecipe.kt" "$P/SlotTemplate.kt" "$ROOT/$REL/StarterTemplates.kt" "$ROOT/tests/templates/StarterTemplateTest.kt"
java -cp "$OUT/starter-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" \
  io.github.artcraftandroid.capcraft.templates.StarterTemplateTestKt \
  "$ROOT/src/crates/concat-project/tests/fixtures/quick_create_commands.json" --check
STUDIO_NATIVE_BASE="$BASE" python3 "$ROOT/tests/templates/test_starter_manifest.py"
