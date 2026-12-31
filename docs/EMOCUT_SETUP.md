# EmoCut 0.0.6-beta — original design and temporary AI connection

EmoCut is an independent modified distribution of CapCraft/Concat, not the official CapCut app.
The new flash icon, splash theme, midnight-violet editor and light/dark home palette replace the
old visible brand. The native Android namespace, project storage layout, renderer and package ID
are deliberately unchanged. Keep the original AGPL and third-party notices, accessible in
Settings → Legal & open-source notices, with the corresponding source button. No warranty.
The UI no longer advertises an upstream GitHub URL in About.

## Smoother preview (not an export resolution limit)

During playback, the preview's longest edge is capped at 960 px, or 720 px on Android low-RAM
devices. Paused preview returns to up to 1920 px. Pixel copying moves off the UI dispatch thread.
These changes reduce playback pixel workload at high resolutions, not a verified FPS claim.
Export dimensions and media remain unchanged. Compare a 1080p project at the same timeline position
on a real ARM64 device before/after, including preview responsiveness, pause detail, and exported MP4.

## Temporary Cloudflare connection, no account required

Cloudflare Quick Tunnels are temporary, best-effort, unsuitable for always-on production and do
not support SSE. EmoCut uses JSON POST requests and a random 256-bit path capability, scoped to one
open project. Never share the complete URL publicly. Cloudflare terminates HTTPS and relays traffic;
only start after deciding the project may be accessed through that service. Stop revokes the URL;
close the Termux process too. No tunnel is started silently or automatically.

1. Open an EmoCut project; select **AI**, enable **Keep connection while switching apps**, then **Start**.
2. On the same Android phone, open Termux. Use a current, security-patched cloudflared. If the
   Termux package is available and current, use `pkg install cloudflared` and `cloudflared --version`.
   If the Google Play Termux repository lacks the package or has a stale version, use your existing
   Debian PRoot (do not reinstall Termux or Debian). In that Debian root shell, follow the official
   Cloudflare signed apt repository instructions:
   ```sh
   curl -4 -fsSL https://pkg.cloudflare.com/cloudflare-main.gpg -o /usr/share/keyrings/cloudflare-main.gpg
   printf '%s\n' 'deb [signed-by=/usr/share/keyrings/cloudflare-main.gpg] https://pkg.cloudflare.com/cloudflared any main' > /etc/apt/sources.list.d/cloudflared.list
   apt -o Acquire::ForceIPv4=true update
   apt -o Acquire::ForceIPv4=true install cloudflared
   cloudflared --version
   ```
   Official docs: https://pkg.cloudflare.com/ and https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/
3. Run the exact command copied from EmoCut:
   ```sh
   cloudflared tunnel --url http://127.0.0.1:8765 --protocol http2
   ```
   Keep that process running. If a pre-existing cloudflared configuration blocks Quick Tunnels,
   do not delete your config; consult the official Quick Tunnel limitations.
4. Copy only the random `https://...trycloudflare.com` origin shown by Cloudflare, return to
   the EmoCut connection dialog, paste it, and tap **Verify connection**. This sends a single
   read-only MCP initialize request to the validated HTTPS origin without following redirects.
5. Tap **Copy verified MCP URL**, then send that full private URL to your trusted assistant
   in a private conversation. The assistant must verify discovery before editing.
6. Finish by pressing **Stop** in EmoCut (or its ongoing notification), then Ctrl+C in Termux.
   New sessions require a new private capability and temporary host.

This release includes the guided setup and verification, not a bundled cloudflared executable.
No live tunnel is claimed until the phone has started the process and the handshake succeeds.
