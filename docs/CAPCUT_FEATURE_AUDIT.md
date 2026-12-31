# Native feature audit and continuation checkpoint — 2026-12-31

Reference requested: CapCut Android as of 2026-12-29, Philippines.
Public reference review, not a physical inspection of a particular CapCut
APK, region/rollout, paid account, or every menu. Therefore exact version
and exhaustive current effects parity are **unverified**. Official CapCut
documentation confirms feature families; availability can vary by device/region.
No CapCut source, proprietary assets, music or service credentials are used.

Sources reviewed:
- https://www.capcut.com/help/update-capcut-app — platform update and rollout variation.
- https://www.capcut.com/help/auto-cut-in-capcut — mobile rhythm-aware auto cuts and modes.
- https://www.capcut.com/resource/capcut-autocut — mobile auto edits and user-adjustable templates.
- https://www.capcut.com/resource/how-to-edit-videos-with-ai-on-your-phone — mobile captions, TTS, removal.
- https://www.capcut.com/resource/how-to-use-capcut — editing, effects, keyframes, reframing and export.
- https://www.capcut.com/resource/how-to-add-capcut-overlays — layering, text, transitions and export.

Base: upstream bearcraft-studios/capcraft-android at
`31b4109dbee216612c5416eb400532e4d01a8a16`, version 0.0.4-beta.
New development checkpoint: 0.0.5-beta, not a published release. Original
work chat's modified source was not recovered, so this is a separate continuation
from its explicitly named upstream baseline, not a claim to restore its
unavailable intermediate changes.

## Feature matrix

**Source present** means inspected upstream implementation or UI is present,
not verified playback. **New/wired** means this milestone connects existing
native functionality to the MCP interface; host tests exercise transport only.
**Missing/unknown** is unresolved, not a disabled fake button.

| Feature family | Source location / status | Verification |
|---|---|---|
| Home, projects, import, autosave, duplicate | MainActivity, HomeScreen, MobileSession, Media. Source present | Physical Android untested |
| Timeline, trim, split, duplicate, reorder, overlays, undo/redo | Timeline.kt, session.rs, commands. New/wired MCP subset | Host transport; UI/render pending |
| Transform, opacity, crop, masking, blend, chroma, speed curves | Editor panels, concat-project model. Source present; transform/opacity/constant speed/keyframes wired | Full feature behaviors pending |
| Keyframes, graph curves and clip animations | GraphsPanel, PreviewOverlay, setClipKey. Key insertion wired; graph editing still manual | No rendered test yet |
| Effects/filter catalogue | 250 distinct package manifests: 78 effects, 84 filters, 49 audio, 39 transitions; exact IDs in native-effect-inventory.csv | Static count; distinct visual behavior not asserted |
| Package previews and parameter sliders | Pickers.kt, frames.rs and WGSL/backend manifests; runtime catalog, numeric effect params and transitions wired | Native preview/export equivalence pending |
| Body tracking, cutout, segmentation, background removal, retouch | concat-vision and related Android panels. Source present, model/runtime quality unverified | No device test |
| Audio import/extract, volume, fades, beat marks, voice effects | Audio panels, beats.rs, speech.rs, native track insert and onsets wired; media extraction manual | No device audio test |
| Caption templates, transcription, text-to-speech | concat-speech, subtitle and speech panels. Source present; basic editable text wired | Natural Filipino TTS quality unverified |
| AutoCut | EditorViewModel.startAutoCut. Source present | Not equivalent to every CapCut AI mode |
| Silence removal, tracking, stabilize, reframe, motion blur, relight | Native modules and panels. Source present | Accuracy/device behavior unverified |
| Downloadable catalog/templates, licensed music library | Upstream README marks music library and downloadable templates not started | Missing; no unlicensed asset bundling |
| Generative AI / text-to-video / dubbing / lip sync parity | No complete verified implementation in source audit | Missing/unknown; requires real models, licenses and runtime |
| Native MCP HTTP | Added local token-authenticated HTTP, project-scoped revision checks, uploads, preview, editing, export, readback | 23 host protocol checks; actual Android compile/run pending |
| Remote access | User-authorized optional HTTPS tunnel + foreground connection option, no cloud deployment | Device/tunnel verification pending |
| Export 480p–4K, FPS, GIF/photo and gallery | Native export module; MP4 MCP job wired, GIF/photo manual | Real modified APK export untested |
| Offline persistence, low-memory performance | Existing local architecture and save routines | No physical Android test, no FPS claims |
| GitHub build | Added PR/main/manual ARM64 debug CI; retained upstream release workflow | YAML/source reviewed, not hosted or built |
| Actual APK, sample native exported MP4 | Device smoke script ready | **Not delivered yet**; native build blocked locally |

No claim of complete parity, 250 tested effects, native export success, or APK
installation. The next release gate is a clean ARM64 Android build and a real
media-import → timeline edit → preview → export → reopen test.
