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

The previously verified, signed beta.24 artifact is bundled as pinned release metadata only (91,760,610 bytes, version code 8242). On an upstream network error, invalid metadata, or API rate limit, the response says `status: "pinned"`; the page says the live check is unavailable and displays the saved release, never calling it latest. A JS-disabled or API-unreachable page still has an official pinned APK link. Live responses are cached for five minutes; offline responses for 30 seconds, and the function has a bounded lookup timeout. No APK bytes or GitHub credentials are embedded.

`GET /api/download?v=<versionName>` redirects directly to the fixed verified GitHub release URL using HTTP 302. The optional exact version name matches the version displayed before clicking; stale version mismatch returns 409 rather than silently choosing another release. Other query parameters, duplicate versions and non-GET/HEAD methods are refused. There is no arbitrary URL input.

## Verified screenshot proof

Six verified Android x86 emulator screenshots from beta.24 are bundled (CI runs 53035723314 and 53048055343, synthetic test image/audio, not physical-device performance proof). To add more **actual device screenshots**, put the authorized captures in `public/assets/screenshots/`, with lowercase/hyphen filenames ending in .png, .jpg, or .webp. Do not include personal project media without permission. Add version and an honest descriptive caption in `public/screenshots.json`:

```json
[
  {"file":"/assets/screenshots/timeline-android.webp","caption":"Timeline editor with imported test image • actual Android x86 emulator","version":"0.0.8-beta.24"}
]
```

The gallery only appears when at least one valid image loads. Native shader imagery in the separate preview section is explicitly described as renders, not device captures. Photo is credited in `public/assets/PHOTO-CREDITS.txt` and the website footer; it is not an endorsement. Preserve the repository's license and third-party notices. Website source is AGPL-3.0-or-later; existing photo license applies separately.

## Local checks

- `npm test`: 32 tests on manifest and route validation (malicious hosts, redirects, corrupt digests, version/downgrade, identity, bounds, missing assets, offline and direct download).
- `npm run dev`: serves the exact public files and both API handlers on http://127.0.0.1:4173; no Vercel account required. Local network sandbox may block Node outbound HTTPS; pinned fallback remains functional. The official GitHub release and manifest were independently retrieved and verified against the parser and digest checks.
- In a browser, test at 320/390 px and desktop widths. Verify mobile CTA, accessible keyboard focus, checksum disclosure, release status, no broken images and actual APK redirect. The local build environment lacked the Chromium binary; browser screenshot capture was not completed here. Confirm on deployed preview before marking visual QA complete.
