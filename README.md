<p align="center">
  <img src="docs/images/emocut-studio-512.png" alt="EmoCut Studio motion flash icon" width="120">
</p>

<h1 align="center">EmoCut Studio</h1>
<p align="center"><strong>Make every moment move.</strong><br>
Native Android video editing, motion effects, creator templates and assisted editing.</p>

<p align="center">
  <a href="https://emocut-downloader.vercel.app/"><img src="https://img.shields.io/badge/Download-Signed%20APK-087B98?style=for-the-badge&logo=android&logoColor=white" alt="Download the latest signed APK"></a>
  <a href="https://github.com/sacredmod1-creator/Capcut/actions/workflows/android-build.yml"><img src="https://img.shields.io/github/actions/workflow/status/sacredmod1-creator/Capcut/android-build.yml?branch=main&style=for-the-badge&label=Android%20build" alt="Android build status"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-2f854a" alt="Android 10 and later">
  <img src="https://img.shields.io/badge/ABI-ARM64-2448a7" alt="ARM64">
  <img src="https://img.shields.io/badge/Engine-Rust%20%2B%20Kotlin-171d23" alt="Rust and Kotlin">
  <img src="https://img.shields.io/badge/Version-1.0.10-087b98" alt="Version 1.0.10">
</p>

<p align="center">
  <img src="docs/images/emocut-interface-preview.webp" width="100%" alt="Source-based illustration of EmoCut daylight home, AI Studio and dark timeline editor">
  <br><sub>Source-based UI illustration using the bundled, licensed home photograph. Not an Android device screenshot.</sub>
</p>

## Download and update

1. Open the [official EmoCut downloader](https://emocut-downloader.vercel.app/) or [latest signed GitHub release](https://github.com/sacredmod1-creator/Capcut/releases/latest).
2. Download the versioned **EmoCut-Studio-…-Signed.apk** for ARM64 Android 10 or later.
3. Open the APK and confirm installation in Android. Existing installations of the permanent package can be updated in place.
4. Future versions are offered automatically when EmoCut opens or returns to the foreground. You can also select **Me → Check for updates**.

Permanent package: `org.emocut.motion`. The stable signing identity is retained across releases. Do not uninstall an older package if it contains projects you still need: it is a separate app with separate data. Never install the CI candidate marked **DO-NOT-INSTALL** over your signed copy. See the [installation guide](docs/STUDIO_INSTALL_AND_SIGNING.md).

## What's new in 1.0.10

- **Temporary relay choices:** Cloudflare stays the default. Optional Pinggy uses a strictly pinned SSH relay without an external terminal or account, only after explicit provider-specific consent. An actual HTTPS MCP check must pass before the private URL is shown. Provider availability and hosted Claude access depend on the network; no speed guarantee. [Connection setup](docs/AI_CONNECTION.md).

## What's new in 1.0.9

- **Remote AI connection reliability:** bounded concurrent HTTP transport prevents one stalled connection from blocking all discovery. Project operations remain serialized and existing capability checks apply.
- **Connection diagnostics:** test the actual HTTPS MCP handshake and tool discovery, see session expiration and client request counts, and reconnect using a fresh private URL. The test verifies MCP compatibility, not hosted Claude sign-in. [Connection setup](docs/AI_CONNECTION.md).
- **Downloader:** simplified footer and installation guidance while retaining accessible required source and notices.

## What's new in 1.0.8

- **Reference expansion:** 12 independent animated motion operators, including panorama remaps, page curl, pinch/bulge, contour lines, halftone, grids, stars, fractal ridges and repeat patterns. 647 static covers and 388 animated previews. [Reference coverage and limitations](docs/EMOCUT_EXOMOTION_REFERENCE_1_0_8.md).

## What's new in 1.0.7

- **Motion design:** twelve new original animated effects with four adjustable controls each. Repeating picture cards, hexagonal tiling, procedural ribbon paths, polar and Voronoi remaps, four-corner gradients, raster shadows and more. 635 static covers and 376 animated previews. [Motion-design pack](docs/EMOCUT_MOTION_DESIGN_1_0_7.md).
- **Property graphs:** independently shape the easing of scale, rotation, position, opacity or other animated properties for the current real keyframe segment. An All properties mode updates active segments only. [Property graph guide](docs/EMOCUT_PROPERTY_GRAPHS_1_0_7.md).
- **Editable native shapes:** 23 searchable shapes including 12 new silhouettes and two existing styles now exposed, with fill, outline, transforms and keyframes. Raster marks remain separate. [Shape guide](docs/EMOCUT_EDITABLE_SHAPES.md).
- **MCP interoperability:** version-aware Streamable HTTP with legacy handshake and modern stateless discovery support, project-scoped effect search and explicit private connection configuration. Compatibility depends on a client's supported transport, auth and protocol version; no universal AI integration or external tunnel success is implied. [Connection guide](docs/AI_CONNECTION.md).

## Highlights from 1.0.6

- **Original effect expansion:** 16 new native animated effects, including Prism Gyroscope, Glitch Packet Cascade, Echo Zoom Stack, Super16 Splice, Holographic Mesh Fold and Aurora Spectrum Fog. Real shader-generated static and motion covers; all previous native packages retained. Publicly documented editing effect families informed the designs, not copied proprietary effect code or assets.
- **Catalogue:** 623 static cover entries and 364 animated previews, including existing filters, transitions and body looks. The new shaders expose adjustable amount, speed and depth.
- **Downloader website:** no raw repository links or host branding in the interface. Same-origin source download and legal document access remain available, with public release hosting still needed. The existing signed update identity is unchanged.

## Highlights from 1.0.5

- **License presentation:** replaced duplicate plain-text repository addresses on the license screen with a clearly labeled corresponding-source button under Included software notices. The original packaged license and notice texts, source rights, and source access remain intact.

## Highlights from 1.0.4

- **Timeline responsiveness:** limit filmstrip and waveform drawing to visible tiles; avoid rendering offscreen lanes, repeated draw-order sorting, and composition work when thumbnails arrive. Host regression tests match 4,009 viewport cases; an illustrative one-hour timeline at 20× zoom reduces the filmstrip loop from 72,000 tiles to 8 visible tiles (plus index searches). This is a work-count test, not a measured device FPS result. Source media and export settings are unchanged.
- **EmoCut License:** one clearly named license entry in About. The project license and source access are prominent; required upstream/component notices remain accessible separately.
- **Compatible updates:** the permanent Android package and pinned signing certificate remain unchanged.

## Highlights from 1.0.3

- **Quick creates:** five original offline portrait templates with replaceable photo or video slots, including photo rhythm, gaming highlights, before/after reveal, mini vlog and cinematic story. [Quick creates guide](docs/EMOCUT_QUICK_CREATES.md).
- **Quick export:** one-tap 720p/30, 1080p/30 and 1080p/60 settings with honest portrait-framing guidance and native bitrate recommendation. [Export profiles](docs/STUDIO_CREATOR_EXPORT_PROFILES.md).
- These tools help creators finish and share short-form edits; they do not guarantee popularity or automatically upload content.

## Highlights from 1.0.2

- **Smart Edit review:** measured audio hits, before/after cut map, per-shot review and explicit soundtrack selection. Safe, revision-checked retiming preserves independent soundtracks and remains one undo step. [Smart Edit review guide](docs/SMART_EDIT_REVIEW_UPDATE.md).
- **Effects discovery:** indexed look search, stable lazy-grid keys, clear result counts and empty search state. [Catalogue changes](docs/STUDIO_CATALOGUE_SEARCH_1_0_2.md).
- Current source changes are versioned here; the downloader and updater only offer builds after verified signed publication.

## Highlights from 1.0.1

- **Branding polish:** refreshed EmoCut Studio app labels and downloader presentation.
- **Compatible updates:** original package, signing identity, and legal source disclosures preserved.

## Highlights from 1.0.0

- **Timeline Navigator:** jump by timecode, step frames precisely, browse clips and navigate edit points or selected keyframes; improved play/pause and end-frame preview. [Navigator guide](docs/EMOCUT_TIMELINE_NAVIGATOR.md).
- **Secure updates:** canonical release versions, stricter download verification, clearer progress and cancellation, retaining the same package and signing certificate.
- **Official downloader:** live release detection, verified download details and an improved responsive interface at [EmoCut Downloader](https://emocut-downloader.vercel.app/).

All previously shipped tools, effects, project backups, Smart Quiet Trim and composition guides remain available. Only published, signed APKs are official updates. Actual Android emulator captures are identified by their app version; physical-device performance is not implied.

## Editing and creative tools

| Area | Features |
|---|---|
| Timeline | Trim, split, move, duplicate, undo/redo, speed curves, keyframes, overlays, multiple tracks and Timeline Navigator |
| Project protection | Offline editable backup and independent restore, checksums, safe archive parsing and dependency validation |
| Visuals | Video effects, filters, transitions, body looks, HSL, masks, image adjustments, animations, named custom presets and preview-only composition guides |
| Audio | Voiceover, audio extraction, sound effects, beat detection, beat-synced Smart Edit, measured music ducking and Smart Quiet Trim |
| Text | Titles, fonts, styles, caption tools, stickers and shapes |
| Creator templates | Save reusable editing recipes with replaceable photo/video slots; import/export and community registry support |
| Output | Video, GIF, photo, resolution, frame rate and conversion controls |

<p align="center">
  <img src="docs/images/emocut-effect-library.webp" width="100%" alt="Selected effect covers extracted from EmoCut's shipped native preview atlases">
  <br><sub>Actual bundled preview cover samples, not third-party effect artwork.</sub>
</p>

<p align="center">
  <img src="docs/images/emocut-filter-transition-render.webp" width="100%" alt="Original filters and transitions rendered on host test fixtures">
  <br><sub>Selected native shader filter and transition outputs on synthetic test clips. Host renderer validation, not phone performance.</sub>
</p>

<p align="center">
  <img src="docs/images/emocut-beta22-cover-refresh.webp" width="100%" alt="Before and after of full photo-based and semantic cover refresh">
  <br><sub>Full-catalog cover refresh: before/after examples. Visual effects are actual shader renders; audio and body previews are original semantic illustrations.</sub>
</p>

Explore the [effects catalogue and verification notes](docs/EMOCUT_EFFECTS_BETA22.md). The app implements its own original presets rather than reproducing another editor's proprietary assets. Body effects use subject masks; these are not facial-landmark tracking. HDR-style tools provide artistic tone effects rather than true HDR conversion.

## AI Studio and MCP

Smart Edit analyzes user-supplied audio to propose cuts, transitions, motion and beat timing without inventing beats. Existing manual framing and project content are preserved when applying supported plans. For external AI editing:

1. Open a project.
2. Tap **AI Studio → MCP Tunnel**.
3. Review the project-scoped access warning, authorize the session and tap **Start tunnel**.
4. Copy the verified private HTTPS URL into a trusted assistant's MCP configuration.

The temporary Cloudflare tunnel is built into the ARM64 app; Termux is not required. Keep the URL private, and tap **Stop** when finished. Sessions are limited in duration and the project remains under the user's control.

- [Smart Edit documentation](docs/EMOCUT_AUTO_EDIT.md)
- [MCP setup](docs/EMOCUT_SETUP.md)
- [Creator slot templates](docs/CREATOR_SLOT_TEMPLATES.md)
- [Community registry deployment](docs/COMMUNITY_CLOUDFLARE.md) — server implementation is available; an operator must deploy/configure the registry before a shared public feed works.

## Build from source

Native Rust engine, Kotlin + Jetpack Compose, Android NDK 29.0.14206865, SDK 37, JDK 21, Rust 1.93.1, cargo-ndk 4.1.2 and Go 1.27.5. Retain the bundled notices because the build packages them into the APK.

On a configured Linux development machine:

```sh
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/29.0.14206865"
cd src
rustup target add aarch64-linux-android
cargo install cargo-ndk --version 4.1.2 --locked
scripts/ffmpeg-mobile.sh aarch64-linux-android
scripts/sherpa-mobile.sh aarch64-linux-android
bash scripts/cloudflared-android.sh arm64-v8a
eval "$(scripts/mobile-env.sh aarch64-linux-android)"
cd crates/capcraft-android/android
./gradlew :app:testDebugUnitTest :app:assembleDebug -Pcapcraft.abis=arm64-v8a --no-daemon
```

GitHub Actions runs the native Android build, MCP protocol, template, updater, UI, backup, audio ducking, named-preset, Quiet Trim, guide geometry and website API tests. The [emulator proof workflow](docs/STUDIO_EMULATOR_SCREENSHOT_PROOF.md) captures actual Android x86_64 screenshots when successful. The [signed publication workflow](docs/STUDIO_UPDATE_PUBLICATION.md) validates the intended package, version and signing certificate before an update becomes public. CI compilation and host tests do not prove physical device performance or installation on every Android phone.

## EmoCut License

EmoCut Studio is distributed under [AGPL-3.0-or-later](LICENSE). Start with the
[EmoCut License](EMOCUT_LICENSE.md) for the project statement, source access
and license terms.

<details>
<summary>Included software notices and credits</summary>

EmoCut Studio is a modified distribution based on
[CapCraft Android](https://github.com/bearcraft-studios/capcraft-android) and
[Concat](https://github.com/jub0t/concat). Original copyright and component
licenses remain applicable. See [upstream notices](NOTICE) and
[third-party notices](THIRD_PARTY_NOTICES.md). The home portrait is a licensed
photograph by [Andrea Musto](docs/HOME_HERO_PHOTO_CREDITS.md).

</details>

EmoCut Studio is not affiliated with or endorsed by ByteDance or CapCut.
