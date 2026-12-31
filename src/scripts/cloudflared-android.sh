#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Build a package-manager-installed executable from verified upstream source.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
VERSION=2026.12.2
SHA=e3d378cd68010c3f911b9ca33b3b3ea434de21ad5b0863ed5ceecaa311247a4a
NDK="${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the installed Android NDK r29}"
TOOL="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
APP="$ROOT/src/crates/capcraft-android/android/app"
ABI="${1:-arm64-v8a}"
case "$ABI" in
 arm64-v8a) ARCH=arm64; TRIPLE=aarch64-linux-android; INTERP=/system/bin/linker64;;
 armeabi-v7a) ARCH=arm; TRIPLE=armv7a-linux-androideabi; INTERP=/system/bin/linker; export GOARM=7;;
 x86_64) ARCH=amd64; TRIPLE=x86_64-linux-android; INTERP=/system/bin/linker64;;
 *) echo "Unsupported ABI: $ABI" >&2; exit 1;;
esac
command -v go >/dev/null; test -x "$TOOL/${TRIPLE}29-clang"
D="$(mktemp -d)"
trap 'rm -rf "$D"' EXIT
curl --fail --location --silent --show-error --retry 3 "https://github.com/cloudflare/cloudflared/archive/refs/tags/$VERSION.tar.gz" -o "$D/source.tar.gz"
printf '%s  %s\n' "$SHA" "$D/source.tar.gz" | sha256sum -c -
tar -xzf "$D/source.tar.gz" -C "$D"
cd "$D/cloudflared-$VERSION"
cp "$ROOT/src/scripts/cloudflared-patches/parent_guard_android.go" cmd/cloudflared/parent_guard_android.go
# Disable optional Sentry crash uploads; fail closed if upstream changes the expected constant.
python3 - <<'PY'
from pathlib import Path
import re
p=Path("cmd/cloudflared/tunnel/cmd.go")
s,n=re.subn(r'sentryDSN\s*=\s*"https://[^"]+"','sentryDSN = ""',p.read_text())
assert n==1, "Unexpected telemetry source"
p.write_text(s)
PY
export GOOS=android GOARCH="$ARCH" CGO_ENABLED=1 CC="$TOOL/${TRIPLE}29-clang" GOTOOLCHAIN=local
export CGO_LDFLAGS="-Wl,-z,max-page-size=16384"
OUT="$APP/build/generated/emocut-cloudflared/jniLibs/$ABI"
ASSETS="$APP/build/generated/emocut-cloudflared/assets/licences"
mkdir -p "$OUT" "$ASSETS"
go build -mod=readonly -trimpath -buildmode=pie -ldflags="-s -w -X main.Version=$VERSION -X main.BuildTime=EmoCut -linkmode=external -extldflags=-Wl,-z,max-page-size=16384" -o "$OUT/libemocut_tunnel.so" ./cmd/cloudflared
chmod 755 "$OUT/libemocut_tunnel.so"
"$TOOL/llvm-readelf" -h "$OUT/libemocut_tunnel.so"
"$TOOL/llvm-readelf" -l "$OUT/libemocut_tunnel.so" | grep -F "$INTERP"
# Android 16 KiB page size compatibility; check each load segment.
"$TOOL/llvm-readelf" -lW "$OUT/libemocut_tunnel.so" | python3 -c 'import sys; a=[int(l.split()[-1],16) for l in sys.stdin if l.lstrip().startswith("LOAD ")]; assert a and min(a)>=16384,a;print("16 KiB ELF LOAD alignment OK")'
cp LICENSE "$ASSETS/cloudflared-LICENSE.txt"
{
 printf 'Cloudflare cloudflared %s (Apache-2.0); source digest %s\nEmoCut modifications: parent-process and 30-minute guard; disabled optional Sentry reporting.\n\n' "$VERSION" "$SHA"
 cat "$(go env GOROOT)/LICENSE"
 go list -mod=readonly -deps -f '{{with .Module}}{{if .Replace}}{{.Replace.Dir}}{{else}}{{.Dir}}{{end}}{{end}}' ./cmd/cloudflared | sort -u | while IFS= read -r module; do
   if [ -n "$module" ] && [ -d "$module" ]; then
     find "$module" -maxdepth 2 -type f \( -iname 'license*' -o -iname 'notice*' -o -iname 'copying*' \) -print0 | sort -z | while IFS= read -r -d '' license; do
       printf '\n--- %s ---\n' "${license#$(go env GOMODCACHE)/}"
       cat "$license"
     done
   fi
 done
} > "$ASSETS/cloudflared-dependency-notices.txt"
printf 'Built and inspected %s\n' "$OUT/libemocut_tunnel.so"
