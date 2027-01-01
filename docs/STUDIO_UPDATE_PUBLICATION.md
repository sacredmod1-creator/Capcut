# EmoCut Studio signed update distribution

The existing Studio app identity is `org.emocut.motion`.
Do not change this or the signing certificate SHA-256
`9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d`.
Users upgrading from an older independently signed Studio APK retain projects;
Android requires its normal installation approval. Never distribute a CI candidate.
Beta.14 is the first build with the user-selected permanent package. Earlier
Studio builds use a different ID and cannot update to it in place; install
beta.14 alongside them, keeping the old projects. Subsequent org.emocut.motion
updates use the in-app updater. Stable 1.0.0 preserves this package and signer; ARM64 upgrades from beta.24 (8242) to stable 1.0.0 (10000992) without uninstalling. The stable ordinal is 99; beta ordinals are 1–98, so beta.99 is invalid and cannot alias stable. The publisher and installed updater accept a maximum of 250 MiB APK size.

## Publish with no private signing key in GitHub
1. Build and test main, then download the exact successful Android CI artifact.
2. Sign the candidate locally with the existing stable Studio signing key using
   `scripts/SignStudioApk.java`; independently verify the certificate and version.
3. Run `python scripts/studio-signed-delta.py create CANDIDATE.apk SIGNED.apk signed-delta.json`.
   The delta contains only public APK material; compressed payloads come from
   the exact CI candidate. The signing key and password never leave the signer.
4. Create `studio-publish/receipt.json` with schema 1, exact numeric runId,
   headSha, and CI artifactName. Create `studio-publish/emocut-update.json` with
   version, release URL, package, ABI, certificate and APK size/SHA plus plain-text
   release notes. Copy the delta to `studio-publish/signed-delta.json`.
5. Push only these three files as a new commit on the `studio-release` branch
   based on the tested main commit. The dedicated publish workflow verifies the
   successful source run, reconstructs the byte-identical signed APK, checks
   SHA-256, package ID, versionCode, ARM64 ABI and the actual signing certificate
   with Android SDK tools, then creates the public GitHub release with the APK
   and update manifest. It rejects non-increasing versions against every published Studio tag (not just the GitHub latest marker), refuses overwrite
   and never publishes a CI candidate. Release tags are `emocut-v<version>`.
   It uses the repository's built-in short-lived GITHUB_TOKEN; no PAT or
   signing secret is required. An approved signed binary is the only payload.
6. Verify both release assets from public HTTPS, including their hashes, before
   announcing an in-app update. The app checks the latest manifest and verifies
   the APK again before opening Android's installation confirmation.

## Local transport validation
On the actual beta.12 CI candidate and signed APK, the reconstruction delta
was 55,092 bytes; the complete restored 104,885,029-byte APK matched SHA-256
`d19c6013f0b8e700da4fb6349c3dcf99cf9cd6420d1c3b4ab65bae393eb3336c`.
Negative tests reject wrong artifact, unrelated URL and nonincreasing update;
synthetic ZIP unit tests reject tampered destination hashes and out-of-bounds
copy operations. This verifies the transport, not physical phone installation.
