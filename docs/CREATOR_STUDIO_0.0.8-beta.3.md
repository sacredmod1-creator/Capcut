# EmoCut Creator Studio update

This revision preserves the native Android + Rust editor and keeps the Studio application ID and stable signing identity introduced in beta.2. Existing Studio projects remain private and can be reopened; the separate legacy EmoCut install is not removed.

## Public reference audit

- [Use and export templates](https://www.capcut.com/help/use-and-export-templates-in-capcut): template browsing, customizable placeholders, preview, export.
- [Replaceable clips](https://www.capcut.com/help/how-to-set-replaceable-material-clips): selected photo/video slots, duration/media restrictions and locked edit structure.
- [Create templates](https://www.capcut.com/help/how-to-create-templates-in-capcut): creator edits a project, explicitly publishes a reusable design for other users.
- [Shake effects](https://www.capcut.com/explore/shaking-effect): public examples of configurable shake, velocity and glitch edits. Independently authored effects; no proprietary assets, private API or database.

These are functional reference points, not a claim of full CapCut parity. No CapCut service or assets are embedded.

## Studio controls

Smart Edit now has a setup/review workflow, real beat-analysis results, and an explicit undoable apply step. MCP Tunnel has a dedicated dialog with private masked URLs, copy, consent, verified state, local mode and Stop. Tunnel credentials are temporary project capabilities and must never be shared publicly.

## Creator template scope and verification

See `docs/CREATOR_SLOT_TEMPLATES.md` for the media replacement workflow, privacy-preserving cover, supported native design elements and explicit limits. The old featured style catalog is removed from the new discovery flow, while its stored recipes and edited drafts are retained. Community sharing needs deployment of our own registry. No network service is preconfigured. Tests: 35 Kotlin codec assertions, Python HTTP workflow, five Worker/D1 integration tests including a data-preserving migration, and ten new GPU effects/50 render probes passed on the host. The regression test for the native command/serialization path and Android compile run in CI. Physical device preview, reopen and export require verification after installation.
