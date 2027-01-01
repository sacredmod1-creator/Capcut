# Actual Android emulator screenshot proof

Use the GitHub Actions **Android emulator screenshot proof** workflow. It runs
on an explicit workflow dispatch or a main-branch push changing the proof
workflow/scripts. The actual tested checkout SHA is recorded in the artifact.
It deliberately does not run on every ordinary release-source update. This
is separate from the stable ARM64 distribution workflow.

## What it does
- Official Android SDK, x86_64 Google APIs Android API 35 system image, and
  Linux KVM acceleration; SwiftShader graphics mode for the headless emulator.
- Existing x86 FFmpeg, sherpa-onnx/ONNX Runtime, Rust/NDK and Cloudflare tunnel
  build paths. A two-line disposable Gradle ABI-copy shim is the sole
  production-source difference while producing the proof APK; it copies the
  existing x86 sherpa-onnx runtime instead of only copying ARM64. The original
  Gradle file is restored by a shell EXIT trap. No test-only UI, feature,
  manifest, package name, version or source-engine change.
- The workflow does not import/use the permanent release signing key, verifies
  the temporary APK uses x86_64 native libraries and not the stable certificate,
  and never uploads or distributes that APK. Only a screenshot/log artifact
  is published to GitHub Actions. The temporary APK is removed afterward.
- Fresh emulator, original synthetic 9:16 PNG created for this test only.
  No personal media and no MCP tunnel started. It opens the app, uses **New
  project → Photos → Select media → Add** via actual visible native UI labels
  and checks the editor preview contains all four large synthetic fixture color
  areas. A black preview cannot pass. The media is imported through the real
  Android picker, after indexing the generated file in Android MediaStore.
- Optional deeper journey selects the main clip via the PlayBar's observed
  bounds and the repository's timeline row constants (the timeline uses a
  Canvas), then opens Effects → Video effects, checks the refreshed catalog,
  applies a native effect, saves a named personal preset and checks it appears.
  The selected clip is validated by the native keyframe control before opening
  the clip effect menu. Failure of this optional UI navigation is reported,
  not faked and not silently counted as proof.
- The license journey opens **Me → About EmoCut Studio → About options →
  EmoCut License** and verifies the absence of a raw repository URL plus a visible, actionable corresponding-source button under Included software notices and
  visibly available Included software notices entry. It then opens those
  notices, verifies the bundled original copyright statements and checks
  back navigation to the branded page and About. Screenshots identify these
  two distinct pages; host APK checks also compare legal assets byte-for-byte
  against the retained originals.

All actual app screenshots are direct byte-for-byte adb exec-out screencap -p
PNGs. The screenshot gate checks active foreground package, expected actual
accessibility UI labels, screen resolution and nonblank pixels; the editor
proof additionally checks fixture-specific pixel colors. Captures are never
drawn, retouched, composited, cropped or synthesized. The generated image is
just the media source imported into the native editor.

Official Android emulator guidance:
- https://developer.android.com/studio/run/emulator-acceleration
- https://developer.android.com/studio/run/emulator-commandline

## Artifact structure
Artifact name **EmoCut-Android-Emulator-Proof-<checkout SHA>**.
- proof-report.json: commit, x86/emulator scope, status, verified screenshot
  relative paths plus SHA-256, required UI labels and optional fixture-color
  counts; optional stages and failure reason if any.
- screenshots/01-home.png: verified app Home (New project visible).
- screenshots/02-media-picker.png: verified Photos picker, selectable media.
- screenshots/03-editor.png: verified native editor, imported synthetic image
  visibly rendered plus Export and Play controls.
- screenshots/04-effects.png: optional real Video effects library with
  My presets/Recent and a known installed effect visible.
- screenshots/05-personal-preset.png: optional saved personal preset visible
  with Apply/Rename/Delete actions.
- screenshots/15-emocut-license.png: optional actual EmoCut License screen.
- screenshots/16-software-notices.png: optional actual retained copyright
  notice screen, separate from the branded main license page.
- screenshots/17-new-effect-search.png: optional actual search result for Orbital Clone Array.
- screenshots/18-new-effect-applied.png: optional actual selection on a synthetic test clip; does not measure physical-device render performance.
- screenshots/19-motion-graph-property.png: optional real editor keyframe property selection and easing preset workflow.
- screenshots/20-editable-shape-fill.png and 21-editable-shape-outline.png: optional actual native Rounded Rectangle with editable Fill/Outline panels.
- diagnostics/: generated source PNG, accessibility XML, ELF/signing/package
  checks, emulator and logcat outputs, step logs. Any NOT-PROOF diagnostic
  PNG and any preview-unverified screenshot must NOT be used as website proof.
  A build or emulator setup failure produces an incomplete proof-report with
  no verified screenshot entries, not an invented gallery.

Publish website gallery images only after reviewing the screenshot files and
proof-report. Use commit and device label: **Android emulator • x86_64 • API 35**.
Do not describe the image as ARM64 device footage, a physical-phone performance
test, successful export, or a verified physical-device update installation.
Optional stages absent in the report are not verified.

## Local verification
- python3 tests/ui/test_emulator_proof.py (5 tests; uses Pillow).
- YAML parse and bash syntax checks for workflow run blocks.
- The actual ABI shim was compared against the beta23 Gradle source: exactly
  two literals change the runtime-copy condition and destination to x86_64.
- Actual emulator operation is not claimed until CI runs. The authoring
  executor has no attached Android SDK, adb, emulator image or /dev/kvm;
  local tests exercise the proof gates and synthetic fixture only. They do
  not produce screenshots for publication.

If CI fails during x86 build/load, inspect the native-library verification,
Gradle and logcat output. If editor preview fails its color check, the actual
renderer did not visibly prove the fixture; retain only successful earlier
proof screenshots and diagnose software Vulkan/runtime compatibility.
