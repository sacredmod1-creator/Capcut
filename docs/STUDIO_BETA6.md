# EmoCut Studio beta.6 — Motion Flash

Beta.6 retains native Kotlin/Rust architecture, installed package identity, existing projects, effect IDs, community/static template data and the pinned Studio update certificate. Version name is 0.0.8-beta.6, ARM64 version code 8062. No private CapCut assets, models, servers or exact full-catalogue parity claimed. Public references include [CapCut transition families](https://www.capcut.com/help/capcut-transitions) and [editor effect/filter categories](https://www.capcut.com/resource/how-to-use-capcut); native algorithms and cover art are independently authored.

## 58 new native styles

38 video effects (28 animated, 10 intentional static), 12 transitions including six beat-edit-style cuts, and eight color filters. **405 native manifests** total: 183 video effects, 106 filters, 67 transitions and 49 audio effects. Dedicated tool categories are not all shown on ordinary pickers. New shelf on Effects, Filters, and Transitions displays every beta.6 style; matching existing categories and IDs is supported in search, and Solar Trace was moved out of the excluded adjustment-tool category into Stylize. Creator-template sync: 266 regular visual effect/filter IDs, 67 transition IDs.

Host WGSL verification: 38 new video shaders and 190 pinned RGBA16Float probes, 114 secondary controls, 38 exact zero bypasses, opaque and mixed-alpha tests; 20 transition/filter shaders with 60 pinned probes, endpoint/identity, response, alpha and distinctness checks. Beat effects are controlled by BPM parameters and beat-style transitions by progress; they are not audio-analysis implementations. Actual physical Android rendering/export not tested.

All **421 offline covers** (356 actual picture shader renders; 49 audio and 16 body illustrations) regenerate with strict mode, no fallback errors. Seven WebP atlas pages total 1,103,882 bytes plus index. Existing bounded off-main cache, same image provenance and native picker path; cover coverage, bounds/size and picker integration tests plus New shelf tests passed.

## Original motion identity

Original warm-white lightning and swept mint/lavender-pink ribbons, midnight plum adaptive icon, themed monochrome resource on API 33+, native static startup splash, matching Home/About and actual loading UI. App name and package unchanged. No strobing or artificial delay. Five host XML/resource tests passed with sampled foreground radius 32.349 dp (<33 dp common adaptive safe circle). See [Motion Flash design](EMOCUT_MOTION_BRAND.md). Visual preview is an offline graphic, not a phone screenshot.

## Safer downloads

The CI temporary artifact and its inner APK now include the exact version and `CI-CANDIDATE-DO-NOT-INSTALL`; a warning text file accompanies the candidate. A configured stable signer must match the pinned digest before a versioned Signed.apk is published. CI without stable signing secrets remains a test candidate; separate private signing produces the owner-delivered update. No changes to existing signing key or application ID. Shell syntax and both filename branches tested locally without using real secrets. Android compilation, candidate signature/package verification and actual update require the full build and device review.
