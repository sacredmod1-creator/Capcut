# EmoCut community on Cloudflare Workers + D1 (optional)

**Current app:** see [Creator slot templates](CREATOR_SLOT_TEMPLATES.md). The legacy schema-1 style UI described here is for compatibility only. Schema 2 supports a creator-approved 96×96 public pixel cover and media-free timeline slots.

This service is compatible with the existing v1 EmoCut Android Templates client. It is an alternative to the self-hosted Python registry. **No VPS, Termux, or always-running phone is required for the shared registry once the owner deploys it.** It is not the per-project Quick Tunnel MCP connection. No public service, account, database or URL has been created as part of this source update.

## Cost and hosting

Cloudflare currently documents Workers Free limits of 100,000 requests/day and 10 ms CPU per request. D1 Free includes 5 million rows read and 100,000 rows written per day, 5 GB total account storage, and 500 MB maximum for a single free database. Quotas are shared across the account and reset daily; requests fail when limits are exceeded. Check current official [Workers limits](https://developers.cloudflare.com/workers/platform/limits/), [Workers pricing](https://developers.cloudflare.com/workers/platform/pricing/), [D1 pricing](https://developers.cloudflare.com/d1/platform/pricing/) and [D1 limits](https://developers.cloudflare.com/d1/platform/limits/). This starter registry is designed for a small community, not unlimited free hosting.

The Worker stores only bounded style JSON, titles, public aliases, descriptions, timestamps, opaque IDs, hashed publisher credentials, reports, and expiring HMAC-based rate counters. It does not store private footage, photos, audio, timeline files, exact source media identifiers or raw IP addresses in D1. Public feed queries use indexes; signup/publish/report have per-peer and per-publisher (publish) rate controls, daily global validated-attempt caps, and atomic storage caps. Expired D1 rate counters are deleted by an hourly Cron trigger. Public reading is limited per isolate (best effort, not a distributed quota); enable edge rate limiting/WAF and monitor analytics for a larger community. Invalid/abusive traffic can still use up account quotas, and the global attempt limits favor cost protection over admission guarantees. Crossing free quotas is a service interruption, not a promise of automatic paid upgrades; keep the account on the Free plan if no paid tier is desired.

## Test locally (no account required)

```sh
cd community-templates/worker
npm ci
npm test
npx --no-install wrangler d1 migrations apply DB --local
npx --no-install wrangler deploy --dry-run
```

The package pins Wrangler 4.177.0 and Miniflare 5.20261217.1. Tests run the real local workerd/D1 emulation using an in-memory test database, not a simulated D1 adapter. The local all-zero database ID is a development placeholder. A deployment dry run compiles the Worker and checks configuration without uploading. No credentials are necessary for these commands.

For a local interactive `wrangler dev` session, use a gitignored .dev.vars file with synthetic, non-production secrets (see .dev.vars.example for shape; provide fresh IDs and values), set the source URL to your actual public corresponding source in local config as needed, and keep Wrangler local. The mobile application intentionally requires HTTPS; use the deployed origin for a real mobile connection instead of relaxing Android network security.

## Deploy manually (owner action)

Follow the official [D1 getting started guide](https://developers.cloudflare.com/d1/get-started/), [Wrangler configuration](https://developers.cloudflare.com/workers/wrangler/configuration/), [Workers environment variables/secrets](https://developers.cloudflare.com/workers/configuration/environment-variables/) and [D1 migrations](https://developers.cloudflare.com/d1/reference/migrations/). These commands operate on your actual Cloudflare account; only run them when you're ready to create the service.

1. Create or sign into your own Cloudflare account. Ensure Workers/D1 Free is the intended plan; set up the workers.dev subdomain in the dashboard if asked.
2. In the worker directory after `npm ci`, run `npx --no-install wrangler login` and `npx --no-install wrangler d1 create emocut-community`. Save the exact database UUID from the CLI. This creates a remote D1 database only after your authorization. Substitute the UUID into the `database_id` placeholder in `wrangler.toml` (or create a private config copy).
3. In the same config, set `EMOCUT_SOURCE_URL` to the public HTTPS URL of this release's corresponding source. This preserves the AGPL-3.0-or-later network source offer at /health; writes are disabled without that setting. Set `EMOCUT_OPEN_SIGNUP = "1"` only if you intend any visitor to create an anonymous individual publisher credential. Default is invite-only.
4. Generate distinct high-entropy secrets (24+ characters) for `EMOCUT_ADMIN_TOKEN`, `EMOCUT_RATE_SECRET`, and optionally `EMOCUT_PUBLISH_TOKEN` (invite credential). Keep them private in the Cloudflare dashboard or Wrangler secret mechanism. The rate secret must stay stable between deployments; it is used to HMAC peer addresses and never returned. The admin secret is not a publisher credential. Do not embed secrets in the APK or commit them.
5. Apply schema to the selected database explicitly: `npx --no-install wrangler d1 migrations apply DB --remote`. Deploy with a local, gitignored, mode-0600 JSON file containing the secrets, for example `npx --no-install wrangler deploy --secrets-file .dev.vars.production.json --strict`. The secrets file is only an example filename; create it privately (see schema below) and delete it when done. The current CLI uploads secrets additively; if withdrawing an existing invite credential, explicitly revoke/rotate it, not just omit it from an update.
6. Copy the actual `https://...workers.dev` origin printed by Cloudflare. Confirm GET /health returns schema 1, the real source URL, and expected `open_signup`. Then in EmoCut → Templates → Community enter the origin (only the origin, no path) and Load public feed. To publish, create/choose a style, Details → Publish to community and either use an invite or Create publisher access if signup is enabled. Tap the public-sharing confirmation. Anyone with that same HTTPS origin can browse; no user media is transferred.

Secrets JSON schema (illustration only; substitute independent real random values):
```json
{"EMOCUT_ADMIN_TOKEN":"<private random admin secret>","EMOCUT_RATE_SECRET":"<private random rate HMAC secret>","EMOCUT_PUBLISH_TOKEN":"<private random invite secret>"}
```

### Optional GitHub Actions deployment

The separate `.github/workflows/community-worker-manual.yml` only uses `workflow_dispatch`; it never runs on pushes, never triggers an Android APK build, and only proceeds from main when input `confirm` equals `DEPLOY_COMMUNITY`. No account or database ID is embedded. A GitHub repository administrator may configure these secrets in repository Settings → Secrets and variables → Actions:

- `EMOCUT_CF_ACCOUNT_ID` — your Cloudflare account ID
- `EMOCUT_CF_API_TOKEN` — a scoped Cloudflare API token authorized for this account's Worker deployment and the selected D1 migrations
- `EMOCUT_CF_DATABASE_ID` — the exact already-created database UUID
- `EMOCUT_COMMUNITY_ADMIN_TOKEN`, `EMOCUT_COMMUNITY_RATE_SECRET`, `EMOCUT_COMMUNITY_PUBLISH_TOKEN` — three distinct private long random secrets

Set the Worker name, real corresponding source URL, and desired signup mode in the explicit dispatch inputs. The job tests locally first, generates a temporary config and restricted secret file, performs a dry run, applies the selected database migrations, and deploys the named Worker. Secret file/config are deleted when the step finishes. The GitHub workflow is also a real deployment action, so do not trigger it unless the account owner has approved the exact target resources and desired public signup status. It cannot create the D1 database on your behalf.

## Moderation and operation

The same v1 API as the Python registry is provided. Use the admin token privately to view GET /v1/admin/reports, moderate a template with DELETE /v1/templates/<opaque-id>, or revoke a publisher credential with DELETE /v1/admin/publishers/<publisher-id>. Deleting a template cascades its reports; revoking an account prevents future publication with its token, not browsing or deletion of all prior posts. Newly issued individual publisher credentials are returned once and only SHA-256 digests are stored. Open signup does not imply identity verification. User-level identity, spam/content policy, robust edge anti-abuse, backups and accessible moderator workflows remain operational responsibilities. Never share administrator or rate-limiting secrets with template users.

## Verification

Local tests passed with pinned Miniflare using the actual emulated D1 database and workerd runtime: strict shared schema validation, duplicate field rejection, read-only public feed, category/offset pagination, token signup and hash-only storage, invite and per-publisher publication, invalid body/path/value rejection, reports, admin-only moderation and revocation, report cascade, atomic capacity trigger, per-peer rate limit, no raw IP in stored rate keys, and disabled-signup mode. Wrangler applied all 20 local SQLite migration statements and completed deployment dry run. Production account behavior, public domain reachability and real-phone HTTPS client use still need operator deployment verification. No backend was deployed.
