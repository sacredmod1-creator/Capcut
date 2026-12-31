# Studio in-app updates

The first updater-enabled APK must be installed manually over the same signed Studio package. Once installed, Home checks on entry no more often than every six hours; Settings → Check for updates always checks on request. A newer verified release manifest opens a version and What's new dialog. Later dismisses that version from automatic alerts (manual checks still work).

The app downloads the APK itself, displays progress, checks free space and limits network size, verifies the exact SHA-256 and byte length, package, newer version code, version name, ARM64 native library and pinned Studio signing certificate, then presents Android's package installer. Android requires the user's installation confirmation; if unknown-source installs are not enabled, the app opens Android's permission setting, never the browser. The user returns and taps Install update. Downloads are cancellable and partial files deleted; unavailable network is nonblocking. No project or edit is changed by the updater. No credentials are sent.

Release protocol: latest non-draft, non-prerelease GitHub release of sacredmod1-creator/Capcut with asset `emocut-update.json`, version-specific tag `emocut-v<versionName>`, exact `EmoCut-Studio-<versionName>-Signed.apk`. The manifest has exactly these fields:
```json
{"schema":1,"package":"io.github.sacredmod1creator.emocut.studio.debug","abi":"arm64-v8a","certificateSha256":"9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d","versionName":"0.0.8-beta.13","versionCode":8132,"size":104885029,"sha256":"<actual 64 lowercase hex>","url":"https://github.com/sacredmod1-creator/Capcut/releases/download/emocut-v0.0.8-beta.13/EmoCut-Studio-0.0.8-beta.13-Signed.apk","notes":"Actual release notes"}
```
The example size is illustrative; metadata must be generated from the exact final signed APK. Never publish a CI candidate. The old upstream tag-based release pipeline is disabled, since it built a different package identity. Only verified Studio builds with the original signer may enter the update feed. Private signing material stays private.

Host tests: `bash scripts/test-update-host.sh`. The Android CI must compile UI/download integration. Physical-device acceptance: install first updater-enabled signed build, create and save a project, publish a higher version's actual signed release, reopen Home, dismiss then check manually, test interrupted download and unknown-source permission, accept installer, confirm version and saved project. No live release or phone upgrade is asserted by host tests.
