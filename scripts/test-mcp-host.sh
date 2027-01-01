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
get com/github/mwiede jsch 2.28.10
(cd "$D"; sha256sum -c "$ROOT/tests/mcp/jsch-sha256.txt")
(cd "$D"; sha256sum -c "$ROOT/tests/mcp/maven-sha256.txt")
CP=$(printf '%s:' "$D"/*.jar); CP=${CP%:}
P="$ROOT/src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/mcp"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath "$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/annotations-26.0.2.jar:$D/jsch-2.28.10.jar" -jvm-target 17 -d "$D/mcp-tests.jar" "$P/LocalMcpServer.kt" "$P/McpTools.kt" "$P/QuickTunnel.kt" "$P/BundledTunnel.kt" "$P/RelayProvider.kt" "$P/PinggyTunnel.kt" "$ROOT/tests/mcp/PinggyTest.kt" "$P/AutoEditPlanner.kt" "$P/NativeAutoEdit.kt" "$ROOT/tests/mcp/SmartEditCoreFixture.kt" "$ROOT/tests/mcp/NativeAutoEditContractTest.kt" "$P/McpVisualTools.kt" "$ROOT/tests/mcp/McpVisualToolsTest.kt" "$ROOT/tests/mcp/ProtocolTest.kt" "$ROOT/tests/mcp/SdkFixture.kt" "$ROOT/tests/mcp/AutoEditPlannerTest.kt" "$P/../ui/editor/panels/EffectStack.kt" "$ROOT/tests/mcp/EffectStackTest.kt"
java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/jsch-2.28.10.jar" io.github.artcraftandroid.capcraft.mcp.ProtocolTestKt
java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.mcp.AutoEditPlannerTestKt
java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.ui.editor.panels.EffectStackTestKt
java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.mcp.McpVisualToolsTestKt

java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.mcp.NativeAutoEditContractTestKt

if [[ "${EMOCUT_TEST_MCP_SDK:-0}" = 1 ]]; then
    python3 "$ROOT/tests/mcp/sdk-smoke.py" java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar" io.github.artcraftandroid.capcraft.mcp.SdkFixtureKt
fi

java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/jsch-2.28.10.jar" io.github.artcraftandroid.capcraft.mcp.PinggyTestKt
if [[ "${EMOCUT_TEST_PINGGY_SSH_FIXTURE:-0}" = 1 ]]; then
    python3 "$ROOT/tests/mcp/pinggy-ssh-fixture.py" java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/jsch-2.28.10.jar" io.github.artcraftandroid.capcraft.mcp.PinggyTestKt
fi

if [[ "${EMOCUT_TEST_PINGGY_LIVE:-0}" = 1 ]]; then
    # Explicit opt-in; only a temporary native protocol fixture, no project/media.
    timeout 85s java -cp "$D/mcp-tests.jar:$D/kotlin-stdlib-2.3.21.jar:$D/json-20250517.jar:$D/jsch-2.28.10.jar" io.github.artcraftandroid.capcraft.mcp.PinggyTestKt --live-synthetic
fi
