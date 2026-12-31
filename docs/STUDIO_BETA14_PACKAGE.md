# Beta.14 permanent app identity

Joshua chose the new separate app package `org.emocut.motion`, keeping the
previous installation and its projects. Beta.14 ARM64 versionCode 8142 is
a separate install. Do not uninstall the former app or clear its data.
Android isolates the two apps, so existing editable project migration is
not automatic. Keep the original signing certificate for all future
`org.emocut.motion` updates. The stable signer and in-app update manifest,
package assertions, FileProvider authority, and release validation agree.
No debug suffix is appended to the chosen application ID; the distributable
candidate is non-debuggable. The 489 native presets, 505 covers, 264 motion
previews, and approved B photograph remain unchanged.
