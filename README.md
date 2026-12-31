# EmoCut Engine 0.1.0

A separate, independently written Android video editor prototype. App ID `org.emocut.engine`, version 0.1.0; it does not install over the existing EmoCut app. Original Java/XML and original vector icon. No CapCraft, Concat, proprietary editor assets, bundled media service, or third-party Android runtime dependencies.

## What works in the source

- Local projects with private asset copies, a versioned atomic timeline document, reopen from project list, and persisted clip order/in-out times.
- Android system document picker for photos and videos, no broad storage permissions; selected files are copied into app-private storage. Up to 50 clips, 512 MiB per imported file.
- Video preview using the device decoder and original audio, and bounded photo preview. Preview a clip or attempt sequential playback of the timeline.
- Trim in/out, reorder, or remove a clip. Removing references does not erase the private source copy. Photo clips have a 3-second default duration and can be trimmed shorter.
- Real MP4 export using Android MediaExtractor and MediaMuxer, with selected AAC audio samples preserved. Export is a **sample remux**, not a rendering pipeline. It does not download any music or audio.

## Export restrictions

Only video-only timelines consisting of matching H.264/AVC streams with matching width, height, color metadata, rotation and codec configuration, and either all without audio or all with compatible AAC audio, are supported. It refuses image-containing timelines, incompatible codecs, mixed audio presence, multiple audio/video tracks, encrypted or partial encoded samples, and nonmonotonic sample timestamps rather than outputting an incomplete edit. Trim starts snap **forward** to a video keyframe; if none remains within the trim, export fails with an explanation. Audio is trimmed against the actual snapped video start. Output duration can differ slightly from the chosen timeline because of keyframe/sample boundaries. Source samples are not recoded or normalized. This early exporter is not a CapCut replacement.

No transitions, compositing, overlays, generated music, AI editing, captions, speed curves, photo-to-video export, arbitrary codec conversion, stabilization, or background removal yet. No cloud upload, network permission or external accounts. Imported files are retained until app data is removed; there is not yet a project/media deletion or recovery UI. Interrupted SAF output copies may leave a partial document at the selected destination.

## Build

With JDK 17, Gradle 8.9, Android SDK 35 (build tools 35.0.0):

```sh
bash scripts/test-host.sh
gradle --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest
```

GitHub Actions builds both debug APKs and uploads the artifacts. The native-engine branch runs separate build and headless Android smoke workflows. The independent branch must not replace the main EmoCut Studio branch; do not merge it into main. Debug certificate is not a production release identity; retain one private release key for future upgrades. Never commit signing keys.

## Tests

- Host timeline tests use only the JDK and real file IO: duration, trim, immutable order, path validation, atomic persistence/replacement, corrupt document rejection, and invalid values.
- The Android instrumentation test imports a synthetic H.264 + silent AAC technical fixture and exercises the same actual remux method used by the app. It checks audio/video tracks, monotonic timestamps, concatenation of two trimmed clips, and explicit photo refusal.
- Run on a connected Android device/emulator with `gradle :app:connectedDebugAndroidTest`. CI is configured to exercise the same test on a headless Android emulator. A physical phone test is still required; do not treat successful host tests or APK assembly as evidence of device playback/export.
- UI smoke checklist: create project → import a compatible local clip → play → trim → add another compatible clip → reorder → return to Projects and reopen → export to Downloads → verify audio using a player. Also import a photo and check export reports unsupported photo rather than silently omitting it.

## Future architecture

Keep this project independent. A future original decoder/compositor/encoder path is needed for arbitrary video combinations, photos, transitions, layered media, effects and audio mixing. Add native integration tests and device memory/FPS measurements before claiming parity or production readiness.
