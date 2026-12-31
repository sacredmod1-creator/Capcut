# Stable EmoCut Studio installation (beta.14 onward)

Earlier GitHub Actions debug builds used the old application ID
`io.github.artcraftandroid.capcraft.debug` but independent debug signing keys.
Android correctly refuses an update with a different certificate. Do not
uninstall that existing installed app or clear its data to make a test build fit.

The permanent Studio package ID is **org.emocut.motion**
and the launcher label is EmoCut Studio. Beta.2–13 used `io.github.sacredmod1creator.emocut.studio.debug`; do not uninstall that app to install beta.14. It can install beside the previous app
without disturbing its projects. The old app and new one have separate private
data directories; projects are not automatically migrated. To transfer existing
projects we can separately guide an authorized backup and restore after verifying
the actual installed IDs. Exporting an MP4 is not an editable-project backup.

## Keep future updates installable

A new Studio APK must always use the same package ID, same signing certificate,
and increasing version code. Do not publish a GitHub-generated debug signing key,
commit a keystore or paste private keys or passwords into chat. Retain a private
backup of the dedicated Studio signing key. The CI build supports the following
repository Actions secrets using the project's existing signing configuration:

- `EMOCUT_STUDIO_KEYSTORE_BASE64` — base64 of the private PKCS#12 signing key
- `EMOCUT_STUDIO_KEYSTORE_PASSWORD`
- `EMOCUT_STUDIO_KEY_ALIAS`
- `EMOCUT_STUDIO_KEY_PASSWORD`

When configured, CI selects the stable Studio signer for the debug app and
uploads **EmoCut-Studio-<version>-ARM64-Signed**. If absent, the workflow still verifies
compilation but uploads **EmoCut-Studio-<version>-ARM64-CI-CANDIDATE-DO-NOT-INSTALL** only. The actual APK inside the archive also includes the version and CI-CANDIDATE-DO-NOT-INSTALL in its filename, alongside a warning text file. This candidate
has a temporary CI signature and should be signed using the stable key before
distribution. It is NOT the signed update for an already installed Studio app.
The private signing material must never appear in public artifacts or the repo.

Android reference: https://developer.android.com/google/play/app-updates

For an owner who has a CI candidate and the dedicated private Studio key,
the included Java helper uses Google's official apksig library to sign and
verify the new APK. Fetch apksig 9.2.1 from Google's Maven repository, verify
its published digest, then run:
```sh
java -cp apksig-9.2.1.jar scripts/SignStudioApk.java \
  EmoCut-Studio-0.0.8-beta.6-CI-CANDIDATE-DO-NOT-INSTALL.apk EmoCut-Studio-0.0.8-beta.6-Signed.apk private.p12 password-file
```
Never put the password itself in the command or source. Verify the package is
`org.emocut.motion` and the signer is the
dedicated Studio certificate before distributing. A re-sign of an old legacy
package is not a migration or a valid update to an existing differently
signed installation.

The stable signed Studio certificate is pinned in the signer helper and the CI
verification step (SHA-256 `9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d`).
A different configured key is rejected; preserve the existing package ID and
certificate across updates. The certificate fingerprint is public, not the key.
