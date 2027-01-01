# EmoCut Studio: Remote AI editing

The native Android editor includes a project-scoped Streamable HTTP MCP endpoint
(application ID `org.emocut.motion`). It is not a universal assistant account,
anonymous editing service, or OAuth provider.

## Connect a trusted client

1. Install the signed build containing the updated MCP code. Open a project,
   then choose the editor’s **MCP Tunnel**.
2. Read the permission text, authorize the temporary session, and select
   Choose **Cloudflare** (default) or **Pinggy** (alternative), authorize the
   selected relay, then press its Start button. Both run inside Android;
   Termux and a relay account are not required for the temporary free mode.
   Pinggy free service describes a 60-minute timeout; EmoCut caps either
   remote session at 30 minutes. Keep the app online. Enable the visible foreground
   service option if switching apps. Android can still terminate the process.
3. Wait until the public HTTPS endpoint is verified. Copy the private URL.
   Its random 256-bit capability in the path is the access key. Never post
   it publicly or share it with an untrusted provider.
4. To connect a compatible Claude custom connector, enter that complete URL
   in Claude's remote connector setup. If the product offers a no-sign-in
   option, this refers to the absence of OAuth: the secret path still
   authenticates every request. Account, workspace and transport restrictions
   may prevent connection. For Claude Code or another compatible HTTP MCP
   configuration importer, use **Copy MCP client config**.
5. For an OpenAI Responses API application, **Copy OpenAI API tool** supplies
   the MCP tool object for the API's `tools` array. It requires explicit tool
   approval; do not disable approvals for unattended editing. This is not an
   automatic consumer ChatGPT integration. Use a supported remote connector
   in ChatGPT only where your account offers one and accepts this URL.
6. Other AI clients must support remote Streamable HTTP MCP and accept a
   capability URL without OAuth. JSON-RPC clients can use the protocol below.
7. In the app, tap **Test Claude / HTTP compatibility** to check HTTPS legacy
   handshake and tool discovery (read-only, no project content). Built-in
   probes are excluded from the session's client request/handshake/tool-list
   counters. These counters do not authenticate a client as Claude. If the
   compatibility test passes but Claude cannot connect, check the connector's
   Authentication setting (No sign in where available), keep the app alive,
   remove/re-add expired URLs, and retry. If no request reaches the app,
   provider-side networking, account restrictions or a stale URL are possible.
   Browser Origin requests are intentionally blocked. A hosted-client login is
   not established by an HTTP compatibility result.
8. Verify with project_list and project_get. Only a returned actual project ID
   and revision establishes editing access. Tap **Stop** when finished; leaving
   the project also ends the scope. Remote sessions expire after 30 minutes.
   Local-only is available for testing on the same device.

The app never displays the full capability in ordinary UI. Config/URL copies
use the sensitive clipboard flag. The selected relay terminates public HTTPS and can inspect the relayed traffic; anyone who
possesses the complete URL can read/change/export the open project until access
ends. Native work already running may finish when Stop is tapped.

## Protocol implementation

- Bounded 4-worker HTTP transport, 8-request waiting queue; project handler
  stays serialized and access revocation closes all outstanding sockets. A slow
  media transfer, partial HTTP header or long native edit does not monopolize
  tool discovery while spare transport capacity remains.
- HTTP POST only, JSON-RPC 2.0, Content-Type application/json, Accept
  application/json, text/event-stream. Responses are synchronous JSON.
  GET/DELETE/SSE streaming is not supported; no session ID is issued.
- Stateless 2026-07-28 supports server/discover, tools/list and tools/call.
  Include MCP-Protocol-Version, Mcp-Method and matching protocol version and
  client capabilities in params._meta. Supply Mcp-Name for tools/call.
  No initialize/notifications in this branch. No task, sampling, prompts,
  resources or request continuation support advertised.
- Legacy 2025-11-25, 2025-06-18, 2025-03-26 use initialize, then
  notifications/initialized, then tools/list and tools/call. The negotiated
  version must be respected; invalid versions and routing mismatches cannot
  mutate a project. Legacy initialized/cancelled notifications return 202.
- Private path required on every call; arbitrary Origin requests, arbitrary
  filesystem paths, shell commands, oversized payloads and invalid arguments
  are rejected. Discovery is private and uncached at the MCP level. No OAuth
  support or hosted-provider certification is claimed.

Official references:
- https://modelcontextprotocol.io/specification/2026-07-28/basic/transports/streamable-http
- https://modelcontextprotocol.io/specification/2026-07-28/server/discover
- https://modelcontextprotocol.io/specification/2025-11-25/basic/transports
- https://support.claude.com/en/articles/11175166-get-started-with-custom-connectors-using-remote-mcp
- https://developers.openai.com/api/docs/guides/tools-connectors-mcp
- https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/

## Editing contract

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
* `effect_search` discovers real native effects by name, ID or category without
  dumping the entire catalog. Example: `{"project_id":"<id>","kind":"effect",
  "query":"blur","limit":20}`. Follow next_offset until null; inspect effect_get
  before applying. Existing effect_list/filter_list remain available.
* Audio onset analysis uses the existing engine and the exact local media.
  It does not fetch songs. Import user-owned or properly licensed audio.
* Project creation/duplication still occurs in the native Home UI, not remote.
  Remote scope is intentionally restricted to the project the owner opened.

See `McpTools.kt` for the declared tools and schemas. The project has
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

## Verification

`bash scripts/test-mcp-host.sh` exercises actual loopback HTTP and a disposable
fixture. To also exercise an installed official Python MCP SDK:
`EMOCUT_TEST_MCP_SDK=1 bash scripts/test-mcp-host.sh`.
Use `scripts/mcp-smoke.py` with a fresh empty device project for physical
Android acceptance; opt into writes only on that disposable project.
Neither host fixture proves physical Android rendering, relay service
availability, nor actual hosted Claude/ChatGPT account compatibility.

## Optional Pinggy HTTPS relay

This is a second, opt-in provider, not an automatic fallback. Stop the current
connection before choosing another provider: a fresh project bridge generates
a new private capability. Pinggy's documented SSH endpoint is free.pinggy.io:443;
EmoCut's embedded SSH client pins the provider's published RSA host-key SHA-256
fingerprint, requests one reverse TCP forwarding to the project loopback port,
and uses only the fixed HTTPS option. No debugger, shell, file sharing, agent,
custom forwarding or persistent credentials are enabled. Both providers
require a verified HTTPS MCP discovery before exposing a private endpoint.
Pinggy may process tunnel traffic and may show its free-service screening page
to browser-like clients; Claude is a programmatic cloud client, but actual
Claude compatibility is not guaranteed. Prefer a read-only compatibility test
and consider the other provider only after Stop. Network availability and
speed vary; neither relay is promised to be faster.

Official provider docs: https://pinggy.io/docs/http_tunnels/ and
https://pinggy.io/help/; screening: https://pinggy.io/docs/http_tunnels/screening/.
Host SDK tests use a synthetic loopback SSH server only. A real Android device
and actual relay HTTPS/Claude connection are required to establish live compatibility.

The optional `EMOCUT_TEST_PINGGY_LIVE=1 bash scripts/test-mcp-host.sh` smoke opens a short-lived relay to a synthetic local server that refuses every tool call, checks modern and legacy discovery, and closes in a finally block. It does not log its capability, expose projects/media, connect to Claude or guarantee mobile speed. A failed/inaccessible provider cannot be called verified.
