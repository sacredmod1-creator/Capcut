# CapCraft 0.0.5-beta — build and test report

## What changed
- Native Kotlin HTTP connection hosted by the existing editor; 37 declared tools
  with strict top-level input schemas, secure random capability, loopback
  listener on port 8765, project scope and revision guard.
- Direct calls use the existing MobileSession API and Threads.commands,
  not a mock state store or disconnected queue.
- Bounded upload plus SHA-256 validation, native import, track insertion,
  transform/trim/split/duplicate/delete, keyframes, actual catalog, beat onsets,
  native preview and MP4 export/download.
- Native settings, AI toolbar, optional explicitly enabled foreground service,
  revocation and scoped temporary files.
- Added Android debug-build workflow, preserved original signed-release workflow.
- Source inventory and a real device smoke test script. Existing engine, assets,
  upstream LICENSE, NOTICE and THIRD_PARTY_NOTICES are retained.

## Verification
Host Kotlin 2.3.21 compiler (JDK 21; JVM 17 target):
- 23/23 actual loopback HTTP protocol/schema/security checks passed, using the
  same server and schemas included in the Android source with a fake handler.
- Kotlin adapter compiled against manually written API-shape stubs derived
  from upstream Rust methods. This checks syntax/types only; not JNI binding
  generation, Android Compose compile or actual rendering.
- A Python script for real native device acceptance was syntax checked.
- The source audit parsed 250 unique manifests (78 effects, 84 filters, 49
  audio, 39 transitions); not a runtime/visual parity measurement.

## Build limitation
Attempt: `./gradlew :app:assembleDebug --no-daemon --console=plain`
The Gradle wrapper failed immediately while fetching Gradle 9.5.1:
`java.net.SocketException: Network is unreachable`.
The current environment also lacks the installed Android SDK/NDK and Rust
toolchain required to rebuild FFmpeg, sherpa-onnx and UniFFI. No compiled
modified APK or actual Android MP4 is claimed. GitHub workflow is supplied;
it has not been pushed or executed. Use Actions or a properly provisioned
Android build computer next, then run the real device acceptance script.
