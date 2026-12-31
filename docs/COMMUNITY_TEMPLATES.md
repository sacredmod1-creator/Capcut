# EmoCut style templates

**Current app:** see [Creator slot templates](CREATOR_SLOT_TEMPLATES.md). The legacy schema-1 style UI described here is for compatibility only. Schema 2 supports a creator-approved 96×96 public pixel cover and media-free timeline slots.

The new Templates tab has Featured (seven original offline styles), My styles (local authoring, customization, JSON import/export), and Community. Home can open a new or existing project, then apply the chosen recipe; the editor's template dialog applies to the currently open project. The template is a style pack, not a copy of the creator's footage or soundtrack. Beat-punch tempo is a preset animation rate, not automatic beat detection; choose a matching BPM or use actual beat analysis/Auto Edit separately.

## Use on a phone

1. Open Templates → Featured, choose Pulse City, Golden Hour, Orbit Shift, Shockwave, Flare Avenue, Northern Glow or Echo Studio. Choose new or existing project. New projects ask for your own photos/videos. Templates cycle their effects over the main image/video clips. They neither trim/move/delete clips nor import media. They merge effects with unrelated effects and preserve existing authored transitions. The style batch is one native undo step. Transitions are clamped to adjacent clip durations.
2. In My styles, Create style lets you choose title, public creator alias, description, category, shot effect, intensity, animation BPM, transition type and duration (up to eight shots). Save locally; Details offers Export JSON and Import JSON can read a strict recipe. No sharing is implicit.
3. Community must point to a real deployed HTTPS registry. Enter the origin, then Load public feed. The app is not shipped with a fake default server. If offline or unconfigured, Featured and My styles still work.
4. To publish, open a local recipe's Details, choose Publish to community, enter the intended server and either a server-issued publishing credential or choose Create publisher access if that server enables open signup. Read and tick the public-sharing confirmation, then Publish publicly. The template's title, alias, description and effect/transition settings are public. The credential is returned once; copy it securely if you want to reuse it. It is not retained in the app. Anyone using that server can browse and reuse a public template. Use creator aliases instead of personal identifiers, and don't put private information in metadata. Public content can be reported to the registry moderator.

## Host an actual community registry

The included `community-templates/server.py` provides a self-hostable Python 3 standard-library HTTP service with a persistent SQLite database. No paid API is needed. It does **not** deploy itself to the public internet. An administrator must deploy it to a server and provide a trusted public HTTPS origin to users.

Local test (binds only loopback):
```sh
export EMOCUT_PUBLISH_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
export EMOCUT_ADMIN_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
python3 community-templates/server.py --bind 127.0.0.1 --port 8787 --db templates.sqlite3
```

For container hosting, build `docker build -t emocut-community community-templates`; run using two **private, distinct** environment variables and a persistent, non-root writable /data volume:
```sh
docker run --rm --name emocut-community \
  -e EMOCUT_PUBLISH_TOKEN -e EMOCUT_ADMIN_TOKEN \
  -v emocut-template-data:/data -p 127.0.0.1:8787:8787 emocut-community
```

Terminate public HTTPS via a trusted reverse proxy (e.g. Caddy/Nginx) on the same host. Proxy only to 127.0.0.1:8787; use request body and connection limits. Do not expose the plain-HTTP origin or publish tokens in source, examples, logs, or the APK. One administrator controls the shared registry. By default creators use an invite token. To allow anyone to obtain an individual anonymous publisher credential, set EMOCUT_OPEN_SIGNUP=1 on the server (and forward that environment variable into the Docker container). Signup is explicitly rate-limited; unique random credentials are returned once, only SHA-256 digests are persisted and the administrator can revoke individual publishers. Public browsing needs neither invite nor publisher credential. A production public community should add stronger identity/quota infrastructure, moderation policy and backups. This starter registry limits requests per socket peer (behind a reverse proxy the application limit will be shared by that proxy, so tune proxy-side limits), caps storage, authenticates writes and supports moderator deletion. It is not a global public account system.

### API v1

- GET /health — schema 1 status and open_signup capability
- POST /v1/publishers — with open_signup enabled; exact empty JSON object returns publisher_id and a one-time generated token
- GET /v1/templates?category=Beat&limit=30&offset=0 — public JSON paginated feed
- POST /v1/templates — media-free v1 recipe, Authorization: Bearer <publisher credential or invite token>
- POST /v1/reports — public report, exact JSON {id, reason}; rate-limited
- GET /v1/admin/reports — admin token
- DELETE /v1/templates/<id> — admin token; removes template and its reports
- DELETE /v1/admin/publishers/<id> — admin token; revokes publisher credential

Recipe JSON:
```json
{"schema":1,"title":"Street pulse","author":"Creator alias","description":"Quick zoom and glow","category":"Beat","shots":[{"effect":"capcraft.beat-punch","strength":65,"bpm":128,"transition":"capcraft.flash-zoom","transition_ms":180}]}
```

Both server and app accept only exact schema fields, bounded string lengths, 1–8 shots, integer strength 10–100, BPM 60–180, transition length 100–500 ms, and known catalog IDs. Arbitrary commands, media paths, uploads, source URLs, and executable code aren't part of the schema. No server fetches URLs. The Android client refuses insecure HTTP, credentials embedded in URLs, paths, fragments, redirects, and oversized replies. Only an explicitly selected origin receives the publishing token.

## Verification

`bash scripts/test-templates-host.sh` runs a pinned JVM compiler check of schema/roundtrip, native command plan preservation and idempotent same-effect merge, invalid values/private fields and HTTPS origin validation; then the Python live local HTTP registry tests. On this development host: 25 Kotlin assertions passed and one end-to-end Python HTTP integration test passed covering 27 requests (health and disabled/enabled signup, generated credential hashing/revocation, auth, publish, public browse/filter/pagination, invalid schemas, report, admin authorization, delete). Native Compose UI and GPU playback still need CI/device validation; no public backend has been deployed.
