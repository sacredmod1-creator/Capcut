# EmoCut 0.0.7-beta.2 — one-tap temporary AI connection

EmoCut is an independent modified CapCraft/Concat distribution with original Flash icon, midnight-violet UI, and six original GPU effects. Legally required notices are in Settings → About EmoCut → Open-source notices & source. No warranty.

## Use the built-in temporary tunnel (no Termux)

1. Open the project you want to share. Tap **AI**.
2. Read the temporary sharing notice. Enable **Keep connection while switching apps** if needed, then tap **Start temporary tunnel**.
3. EmoCut starts the packaged Cloudflare daemon and requests a temporary Quick Tunnel. It waits for the generated HTTPS origin and verifies the MCP initialize through that URL.
4. When **Connected • verified** appears, tap **Copy MCP URL**. Send only the full private URL to a trusted assistant.
5. Press **Stop** in EmoCut or the notification. Closing the project also stops access. A daemon has a maximum 30-minute session; the private URL is never saved to disk. Start a fresh session if disconnected.

Quick Tunnels are free best-effort development connections, not permanent production endpoints; they may rate-limit or fail on some networks. Cloudflare relays project traffic and terminates HTTPS. The private 256-bit MCP capability limits access to the chosen active project; do not publish it. A tunnel is never opened automatically at launch. Local-only mode remains available. Cloudflare Quick Tunnels do not support SSE; EmoCut uses bounded JSON POST, including proxy chunked bodies.
Reference: https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/

## Build

CI installs Go 1.27.5 and Android NDK r29, downloads the pinned Cloudflare cloudflared v2026.12.2 source archive (SHA256 e3d378cd68010c3f911b9ca33b3b3ea434de21ad5b0863ed5ceecaa311247a4a), patches it to disable optional Sentry reporting and stop after parent death or 30 minutes, cross-compiles Android PIE using NDK, checks 16 KiB alignment and packages it in the native library directory. Cloudflare and dependency notices ship in the app. No runtime executable download, shell command input, or Termux is required. The app uses package-installed executable files to avoid Android writable-code execution restrictions.
Before a local Gradle build, set ANDROID_NDK_HOME and run `bash src/scripts/cloudflared-android.sh arm64-v8a`; build other configured ABIs individually. CI currently ships ARM64.
The CI APK verification requires presence of the daemon and license. Physical-device launch, connectivity, and timeline MP4 tests are separate; do not claim they are passed from host tests alone.
