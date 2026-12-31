# Editable project backup (offline)

From **Home → Projects**, open a project's overflow sheet and choose **Save editable backup**, then select a destination in Android's system document picker. This produces an editable `.emocut.zip` bundle, not an exported MP4. Use **Restore editable backup** on the Projects tab and choose that file. A validated backup is imported as a new independent draft; it never replaces the original or another project with the same title. Open the restored project and continue editing or exporting as usual.

The app processes the bundle locally, without an account or network request. A selected system document provider may itself offer cloud storage. The backup contains private source media, text, and other project files: share it only with people you trust. Checksums detect corruption, not malicious authorship; this format is not encrypted.

## Format and safety

- Schema 1: validated current native `concat.json` document + SHA-256 inventory in `backup.json` + project-relative files in `project/`. All project media (photo, video, audio), local imported fonts, timeline settings, IDs, effects, keyframes and generated dependencies are preserved. Absolute device-local paths become portable project paths and are restored under a fresh private project directory.
- Device import URI history, temporary files, and unreferenced regeneratable caches are excluded. Required path-keyed cutout masks/user strokes and stabilization data are included and their native FNV path hashes are rewritten.
- Missing dependencies, unfilled placeholders, unrecognized/legacy native document versions, unsupported custom global LUT package references, or external media paths fail explicitly; the archive will not silently delete them or alter the global app catalogue.
- Bounded ZIP: under 2 GiB compressed or expanded, up to 4096 entries, up to 1 GiB per asset, 16 MiB document and 4 MiB manifest. The importer rejects traversal, links, encryption, ZIP64, multi-disk archives, duplicate/malformed JSON, mismatched checksums and unlisted entries. It requires available disk space, stages outside the project library, performs a native document validation, and atomically commits a newly named folder. Failed/cancelled restores clean the staging folder.
- Creating a backup checks for edits or media changes during packing. Both export and restore use a cancellable progress dialog. Provider document writers do not guarantee atomic writes; if an export is interrupted during provider output, the app reports that the selected document may be incomplete. Remove that incomplete file before retrying. The original project is not affected.

## Verification

Run `bash scripts/test-project-backup-host.sh` (pinned Kotlin compiler/JSON jars, verified hashes). Optionally use an existing verified dependency directory via `KOTLIN_TEST_JARS=/path/to/pinned-jars`.

Host fixtures cover native document relationships, portable paths, multiple fresh restores, local media/font/generated files and cutout/stabilization remapping, corruption and malformed archives, missing dependencies, cancellation, source preservation, and size limits. Android SAF provider interoperability and a physical-device edit/reopen/export round trip need device testing; host fixture native validation is a stand-in for the actual UniFFI validator used by the app.
