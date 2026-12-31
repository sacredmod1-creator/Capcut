<p align="center">
  <img src="docs/images/emocut-studio-512.png" alt="EmoCut Studio motion flash icon" width="120">
</p>

<h1 align="center">EmoCut Studio</h1>
<p align="center"><strong>Make every moment move.</strong><br>
Native Android video editing, motion effects, creator templates and assisted editing.</p>

<p align="center">
  <a href="https://github.com/sacredmod1-creator/Capcut/releases/latest"><img src="https://img.shields.io/badge/Download-Signed%20APK-087B98?style=for-the-badge&logo=android&logoColor=white" alt="Download the latest signed APK"></a>
  <a href="https://github.com/sacredmod1-creator/Capcut/actions/workflows/android-build.yml"><img src="https://img.shields.io/github/actions/workflow/status/sacredmod1-creator/Capcut/android-build.yml?branch=main&style=for-the-badge&label=Android%20build" alt="Android build status"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-2f854a" alt="Android 10 and later">
  <img src="https://img.shields.io/badge/ABI-ARM64-2448a7" alt="ARM64">
  <img src="https://img.shields.io/badge/Engine-Rust%20%2B%20Kotlin-171d23" alt="Rust and Kotlin">
  <img src="https://img.shields.io/badge/Status-Beta-087b98" alt="Beta">
</p>

<p align="center">
  <img src="docs/images/emocut-interface-preview.webp" width="100%" alt="Source-based illustration of EmoCut daylight home, AI Studio and dark timeline editor">
  <br><sub>Source-based UI illustration using the bundled, licensed home photograph. Not an Android device screenshot.</sub>
</p>

## Download and update

1. Open [Latest release](https://github.com/sacredmod1-creator/Capcut/releases/latest).
2. Download the versioned **EmoCut-Studio-…-Signed.apk** for ARM64 Android 10 or later.
3. Open the APK and confirm installation in Android. Existing installations of the permanent package can be updated in place.
4. Future versions are offered automatically when EmoCut opens or returns to the foreground. You can also select **Me → Check for updates**.

Permanent package: `org.emocut.motion`. The stable signing identity is retained across releases. Do not uninstall an older package if it contains projects you still need: it is a separate app with separate data. Never install the CI candidate marked **DO-NOT-INSTALL** over your signed copy. See the [installation guide](docs/STUDIO_INSTALL_AND_SIGNING.md).

## What's new

- Clean, responsive About layout; compact version labels and optional in-app updates.
- Automatic update checks without interrupting timeline editing; verified APK download and the standard Android installer.
- Original motion flash icon, light home and dark native editor, creator-template gallery and AI Studio.
- 587 native preset manifests (337 video effects, 120 filters, 81 transitions and 49 audio presets), plus 20 mask-based body looks.
- 607 static effect covers and 348 animated previews. Covers and preview textures are loaded on demand.
- Offline audio ducking: select separate voice and music clips, examine the measured level envelope, then apply undoable volume keys. [Limits and usage](docs/EMOCUT_AUDIO_DUCKING.md).
- Named, reusable effect and filter presets with adjustable values, Recent, rename/delete and ranked search. [Preset guide](docs/VISUAL_PRESETS_BETA23.md).
- Editable project backup and restore through Android’s document picker. Restore creates a new independent draft, with checksummed, portable media and timeline data. [Backup guide and format limits](docs/emocut-editable-backup.md).

The beta.20 update restored the compact About screen with a separate Legal information view. EmoCut-specific modification licensing and upstream/dependency notices are shown in separate tabs. Only a published, signed release is installable as an official update.

## Editing and creative tools

| Area | Features |
|---|---|
| Timeline | Trim, split, move, duplicate, undo/redo, speed curves, keyframes, overlays and multiple tracks |
| Project protection | Offline editable backup and independent restore, checksums, safe archive parsing and dependency validation |
| Visuals | Video effects, filters, transitions, body looks, HSL, masks, image adjustments, animations and named custom presets |
| Audio | Voiceover, audio extraction, sound effects, beat detection, beat-synced Smart Edit and measured music ducking |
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

GitHub Actions runs native Android build, MCP protocol, template, updater, UI, backup, audio ducking and named-preset checks. The [signed publication workflow](docs/STUDIO_UPDATE_PUBLICATION.md) validates the intended package, version and signing certificate before an update becomes public. CI compilation and host tests do not prove physical device performance or installation on every Android phone.

## Project credits and license

EmoCut Studio builds on the work of [CapCraft Android](https://github.com/bearcraft-studios/capcraft-android) and [Concat](https://github.com/jub0t/concat). Distributed under [AGPL-3.0-or-later](LICENSE), with a separate [EmoCut Studio contribution license statement](EMOCUT_LICENSE.md), [upstream notices](NOTICE) and [third-party notices](THIRD_PARTY_NOTICES.md). The home portrait is a licensed photograph by [Andrea Musto](docs/HOME_HERO_PHOTO_CREDITS.md). EmoCut Studio is not affiliated with or endorsed by ByteDance or CapCut.
