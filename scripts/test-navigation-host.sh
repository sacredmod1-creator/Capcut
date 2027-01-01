#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
if [ "$#" -gt 0 ]; then
    D="$1"
    mkdir -p "$D"
else
    D="$(mktemp -d)"
    trap 'rm -rf "$D"' EXIT
fi
base=https://repo.maven.apache.org/maven2
get(){ test -s "$D/$2-$3.jar" || curl -fsSL --retry 2 "$base/$1/$2/$3/$2-$3.jar" -o "$D/$2-$3.jar"; }
for a in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime kotlin-daemon-embeddable; do get org/jetbrains/kotlin "$a" 2.3.21; done
get org/jetbrains/kotlin kotlin-reflect 1.6.10
get org/jetbrains/kotlinx kotlinx-coroutines-core-jvm 1.8.0
get org/json json 20250517
get org/jetbrains annotations 26.0.2
(cd "$D"; sha256sum -c "$ROOT/tests/mcp/maven-sha256.txt")
CP=$(printf '%s:' "$D"/*.jar); CP=${CP%:}
P="$ROOT/src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$D/kotlin-stdlib-2.3.21.jar:$D/annotations-26.0.2.jar" -jvm-target 17 -d "$D/navigation-tests.jar" "$P/TimelineNavigation.kt" "$P/PlaybackGate.kt" "$P/CreatorExportProfile.kt" "$ROOT/tests/navigation/TimelineNavigationTest.kt" "$ROOT/tests/navigation/CreatorExportProfileTest.kt" "$P/panels/MotionGraphPlanner.kt" "$ROOT/tests/navigation/MotionGraphPlannerTest.kt"
java -cp "$D/navigation-tests.jar:$D/kotlin-stdlib-2.3.21.jar" io.github.artcraftandroid.capcraft.ui.editor.TimelineNavigationTestKt

java -cp "$D/navigation-tests.jar:$D/kotlin-stdlib-2.3.21.jar" io.github.artcraftandroid.capcraft.ui.editor.CreatorExportProfileTestKt

java -cp "$D/navigation-tests.jar:$D/kotlin-stdlib-2.3.21.jar" io.github.artcraftandroid.capcraft.ui.editor.panels.MotionGraphPlannerTestKt
