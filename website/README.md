# EmoCut Studio official download website

A standalone, mobile-first static HTML/CSS/JS download website plus two native Vercel Node.js functions. No npm dependencies, account credentials, analytics, user submissions, advertising or APK proxy. Public assets are the repository's existing original logo, approved licensed photograph and actual native render/contact sheets. Render sample labels explicitly distinguish these from Android device screenshots.

## Deploy to Vercel

In your authorized Vercel account, import the existing GitHub repository `sacredmod1-creator/Capcut` (main branch) as a project:
- **Root Directory**: `website` (separate from the native Android build).
- **Framework preset**: Other; `vercel.json` sets static output to `public` with blank install and build commands.
- **Node.js**: 22.x (from `package.json`).
- Do not add any public secrets, GitHub tokens or credentials. No environment variables are required.
- Deploy, open the returned production deployment URL, and confirm that the main page, `/api/latest`, and `/api/download` work. Vercel Git integration redeploys source changes; APK releases are discovered dynamically via the GitHub release manifest, without rebuilding the site each time.

Official docs: [Vercel monorepo root directory](https://vercel.com/docs/monorepos), [Node.js functions](https://vercel.com/docs/functions/runtimes/node-js), [static configuration](https://vercel.com/docs/project-configuration/vercel-json).

## Release trust model

`GET /api/latest` checks **only** the fixed repository's published latest release API. It validates the release tag, exact APK and manifest filenames and URLs, uploaded asset state, public GitHub SHA-256 asset digests and sizes, expected Android package/ABI/signing certificate fingerprint, numeric version code and minimum pinned version. The manifest is bounded, hashed against its GitHub asset digest, and only explicitly recognized HTTPS GitHub release asset hosts may receive a redirect. APK bytes never transit Vercel. The APK fingerprint shown by the website is the signature identity verified by the release pipeline and recorded in the manifest, not a fresh APK signature computation by the site. The installed app and Android also check signing identity during installation; the user may verify the listed complete-file checksum independently.

The bundled saved release is whatever verified manifest is checked into `lib/pinned-release.json`. The current verified stable 1.0.5 artifact is 91,920,434 bytes, version code 10005992. Do not substitute fixture metadata for a real signed release. On an upstream network error, invalid metadata, or API rate limit, the response says `status: "pinned"`; the page says the live check is unavailable and displays the saved release, never calling it latest. A JS-disabled page links to the same-origin, explicitly pinned download route. During an upstream outage that route validates the saved manifest locally, without contacting GitHub metadata. If the download service itself is unavailable, the legal disclosure retains the exact saved release archive link. Live responses are cached for five minutes; offline responses for 30 seconds, and the function has a bounded lookup timeout. No APK bytes or GitHub credentials are embedded. The release badge is neutral until a validated stable version is selected; a stable release is labeled Stable, historical version names are preserved. The Check version control can retry the live check without discarding an already verified newer build. The display limits What's new to three important manifest notes.

`GET /api/download?v=<versionName>` redirects directly to the fixed verified GitHub release URL using HTTP 302. The optional exact version name matches the version displayed before clicking; stale version mismatch returns 409 rather than silently choosing another release. All marketing download links use same-origin routes. `GET /api/download?v=<pinnedVersion>&saved=1` selects only the current bundled, validated signed release; it never accepts arbitrary archive versions. A checked newer release that becomes unavailable remains labeled as last checked, with a separately labeled saved-release option and downgrade warning. Other query parameters, duplicate versions/modes and non-GET/HEAD methods are refused. There is no arbitrary URL input. The HTTP 302 destination remains the actual official GitHub release host; this is not a concealed/proxied download or change to repository visibility. The marketing UI uses neutral product branding rather than repository promotion. A discreet EmoCut License disclosure retains corresponding source access, the full AGPL terms and saved archive; its Included software notices and credits disclosure retains upstream/third-party notices and attribution.

## Change the saved release after publication

Only after verifying the signed release APK, asset digest, package, certificate and public release manifest, replace `lib/pinned-release.json` with that exact published manifest and run `npm run sync:pinned`. This updates all offline/no-JavaScript fallback APK links, version name/code, size, fingerprints, channel and the at-most-three release notes in the static HTML. Run `npm test`; its first check prevents stale static metadata being shipped. Never change only a version label without the actual signed artifact metadata.

Version codes use the Android release scheme. Stable 1.0.0 is 10000992; numbered previews reserve suffixes 1–98 and stable reserves 99. Beta.99 is rejected to prevent version-code aliasing. Maximum numeric Android code is 2,100,000,000 and APK size is capped at 250 MiB, consistent with the app updater and publisher.

## Verified screenshot proof

Thirteen verified Android x86 emulator screenshots are bundled: eleven from 1.0.3 (CI run 53098879398), one from 1.0.4 (CI run 53124583865: timeline), and one from 1.0.5 (CI run 53127506247: license). Synthetic test image/audio; not physical-device performance proof. To add more **actual device screenshots**, put the authorized captures in `public/assets/screenshots/`, with lowercase/hyphen filenames ending in .png, .jpg, or .webp. Do not include personal project media without permission. Add version and an honest descriptive caption in `public/screenshots.json`:

```json
[
  {"file":"/assets/screenshots/timeline-android.webp","caption":"Timeline editor with imported test image • actual Android x86 emulator","version":"1.0.3"}
]
```

The gallery is shown prominently above shader samples only when at least one valid image loads. Captions automatically mark a screenshot as historical when its version differs from the displayed release. Historical captures never represent a different release. Native shader imagery in the separate preview section is explicitly described as renders, not device captures. Photo is credited in `public/assets/PHOTO-CREDITS.txt` and the website footer; it is not an endorsement. Preserve the repository's license and third-party notices. Website source is AGPL-3.0-or-later; existing photo license applies separately.

## Local checks

- `npm test`: pinned HTML consistency and 40 tests on manifest and route validation (malicious hosts, redirects, corrupt digests, version/downgrade, identity, bounds, missing assets, offline and direct download).
- `npm run dev`: serves the exact public files and both API handlers on http://127.0.0.1:4173; no Vercel account required. Local network sandbox may block Node outbound HTTPS; pinned fallback remains functional. The official GitHub release and manifest were independently retrieved and verified against the parser and digest checks.
- In a browser, test at 320/390 px and desktop widths. Verify mobile CTA, accessible keyboard focus, checksum disclosure, release status, no broken images and actual APK redirect. The optional `tests/browser-smoke.py` uses Playwright (with `CHROMIUM_EXECUTABLE` for an installed Chromium if needed), authentic screenshot files, and explicit synthetic stable metadata to exercise rendering without falsely presenting a new release as published. `EMOCUT_PROOF_DIR` overrides the local screenshot destination. Confirm live deployed metadata and layout after publication; mock stable browser screenshots are not release proof.
