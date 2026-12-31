# CapCraft Native AI Connection — development milestone

This fork preserves the upstream Rust compositor, timeline model, rendering/decoding,
UniFFI bridge, Android Compose editor and AGPL-3.0-or-later notices. It adds a
project-scoped, local Streamable HTTP MCP HTTP endpoint. It is not a CapCut
distribution or an EmoMotion/Vercel synchronizer.

## Build and install (not built in this handoff)

Use the repository's existing Android toolchain instructions with Android API 37,
NDK 29.0.14206865, Rust 1.93.1, cargo-ndk 4.1.2 and JDK 21. The new
`.github/workflows/android-build.yml` is a PR/main/manual build for ARM64.
Run it in your own authorized repository. It downloads native prerequisites,
runs the host protocol test and Android unit-test/compile tasks, and uploads
`CapCraft-MCP-ARM64-debug.apk`. No hosted CI has been triggered in this handoff.
The original `release.yml` remains available for user-signed releases.
The debug variant has the upstream `.debug` application ID suffix; never
uninstall an existing editor (or its projects) just to try a new signing key.

## Connect your own assistant

1. Use the **modified APK after building it**, not a release of the upstream app.
2. Open a project. Select the new **AI** button in its editor toolbar
   (Settings → AI Connection also explains how).
3. Select **Start**. Copy the private URL. Default: localhost port 8765,
   with a fresh 256-bit random capability in its path. Only the selected
   project is shared. Keep the token private; stop revokes it immediately.
4. By default the connection stops when the editor backgrounds. If intentionally
   switching to ChatGPT or another app on the same phone, enable “Keep
   connection when switching apps” *before* Start. This requests a visible
   foreground service with a Stop notification. Android may still terminate
   the process; no automatic reconnect or grant persists across process death.
   Leaving the project or tapping Stop revokes the connection. A native edit
   already running can finish, but new requests cannot enter.
5. Local clients can use the copied URL directly. A remote assistant cannot
   reach Android localhost. To use remote access, the device owner must
   independently authorize and start a secure HTTPS reverse tunnel to
   `http://127.0.0.1:8765`. For example if Cloudflare Tunnel is already
   installed in Termux, start `cloudflared tunnel --url http://127.0.0.1:8765`
   before opening the editor, then choose the background option and Start.
   Replace the localhost origin in the copied MCP URL with the resulting
   authorized HTTPS hostname, keeping the private path exactly. Do not publish
   the capability URL or expose the server publicly without the token.
   Do not forward a phone filesystem, local shell or unrelated project.
   No third-party service is automatically contacted by this feature.
6. Verify from the connected client: `initialize`, `tools/list`, then
   `project_list`, `project_get`. Only a returned actual project revision
   establishes editing access. No simulated online state or Vercel queue.

## Protocol

POST JSON-RPC 2.0, content type application/json, MCP protocol 2025-03-26;
Accept application/json, text/event-stream. Responses are JSON; notification
acknowledgement is 202. GET returns 405; standalone server-pushed SSE is not
implemented. No browser Origin is accepted. Token capability in the URL is
mandatory for every call. It is not printed in logs; rotate by Stop/Start.
No arbitrary shell, filesystem paths, external URLs or raw arbitrary engine
commands are accepted. Body and chunk sizes are limited.

* Call project_list: get opaque single-project ID and current revision.
* All other project calls require project_id; edit calls also require revision
  (a string from project_get). Native revision is rechecked on the serialized
  command dispatcher immediately before a mutation. Stale edits return error.
* Times: integer microseconds, project start at 0. Canvas widths and heights
  must be even, bounded, and at most 8,388,608 pixels. Export is bounded.
* Native operations update the **same MobileSession** as manual editing and
  return a native revision. Each mutation attempts immediate save; if saved=false
  read back the revision and save before continuing, do not repeat the edit.
  Canvas and FPS are two undo steps; transforms combine as one native batch.
* Upload: create with name, total_bytes (max 64 MiB), lower-case SHA-256, offset
  0, and data_base64 (max 256 KiB raw bytes). Subsequent chunks use upload_id,
  offset and data_base64. Exactly two staged uploads at most. Check next_offset.
  media_import verifies full SHA-256 and copies to the project's media folder,
  invoking the native importer. Then use media_layer_add or audio_track_add.
  Paths are private; no filesystem read tool.
* Native previews return an image content block (JPEG). Native export returns
  export_id, poll export_status until complete, then sequential export_download
  (up to 256 KiB per chunk); check bytes and EOF. Do not start a second export
  until finished. Export files are temporary; the remote client saves its copy.
* effect_list/filter_list expose actual runtime packages; effect_get exposes
  parameter limits. No cosmetic fake effects.
* Audio onset analysis uses the existing engine and the exact local media.
  It does not fetch songs. Import user-owned or properly licensed audio.
* Project creation/duplication still occurs in the native Home UI, not remote.
  Remote scope is intentionally restricted to the project the owner opened.

See `McpTools.kt` for the actual 37 declared tools and schemas. The project has
a native bridge implementation, not merely a tool-list/queued response.
Android runtime parity of the bridge remains to be tested.

## Real device acceptance

Install the test APK on a supported ARM phone or test environment. Open a new
empty project; start the connection. Run:

```sh
python3 scripts/mcp-smoke.py --write --out ./mcp-smoke-output
```

The script prompts for the private URL, uses original generated geometry and
a click-test WAV (no copyrighted tracks), and refuses a nonempty project.
It imports media, sets canvas, adds text/audio and native keys, reads beat
onsets, optionally applies a real catalog glow, fetches a real preview and
exports/downloads MP4. Review the decoded output, audio, UI timeline,
undo/redo, stop/restart, save/reopen and physical performance. The script is
supplied but has **not** been run on Android in this handoff.
