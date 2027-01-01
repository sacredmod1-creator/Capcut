#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
D="$(mktemp -d)"
trap 'rm -rf "$D"' EXIT
base=https://repo.maven.apache.org/maven2
get(){ curl -fsSL --retry 2 "$base/$1/$2/$3/$2-$3.jar" -o "$D/$2-$3.jar"; }
for a in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime kotlin-daemon-embeddable; do get org/jetbrains/kotlin "$a" 2.3.21; done
get org/jetbrains/kotlin kotlin-reflect 1.6.10
get org/jetbrains/kotlinx kotlinx-coroutines-core-jvm 1.8.0
get org/json json 20250517
get org/jetbrains annotations 26.0.2
(cd "$D"; sha256sum -c "$ROOT/tests/mcp/maven-sha256.txt")
CP=$(printf '%s:' "$D"/*.jar); CP=${CP%:}
P="$ROOT/src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/templates"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/annotations-26.0.2.jar" -jvm-target 17 -d "$D/tests.jar" "$P/TemplateRecipe.kt" "$P/SlotTemplate.kt" "$P/TemplateCommunity.kt" "$ROOT/tests/templates/TemplateTest.kt"
java -cp "$D/tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.templates.TemplateTestKt
E="$ROOT/src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$D/kotlin-stdlib-2.3.21.jar:$D/annotations-26.0.2.jar" -jvm-target 17 -d "$D/perf.jar" "$E/ThumbRequestGate.kt" "$ROOT/tests/perf/ThumbRequestGateTest.kt" "$E/VisibleTiles.kt" "$ROOT/tests/perf/VisibleTilesTest.kt"
java -cp "$D/perf.jar:$D/kotlin-stdlib-2.3.21.jar" io.github.artcraftandroid.capcraft.ui.editor.ThumbRequestGateTestKt
java -cp "$D/perf.jar:$D/kotlin-stdlib-2.3.21.jar" io.github.artcraftandroid.capcraft.ui.editor.VisibleTilesTestKt
python3 "$ROOT/tests/templates/test_registry.py"

python3 "$ROOT/tests/templates/test_template_layout.py"
python3 "$ROOT/scripts/sync-template-catalog.py" --check
