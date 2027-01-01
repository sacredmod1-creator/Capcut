# ExoMotion reference coverage: Studio 1.0.8

Reference: the owner-supplied public ExoMotion checkout at commit `60037120d78836e833e7b3eacf090cc14b699147`. Its repository declares MIT and its own documentation describes the rebuild as partial. We use the 251 descriptor names and general documented effect families as an engineering inventory, not any private XML, captured proprietary covers, copied reference assets, or claim of Alight Motion equivalence.

The reproducible baseline comparison against the 615 installed Studio 1.0.7 manifests is in `exomotion-reference-audit-1.0.8.json`. Of the 251 descriptor rows, 196 are tagged as publicly documented; 29 have a normalized name match in the baseline. Those matches are **not** proven feature equivalence. Twelve independently implemented family candidates have actual host GPU evidence; 210 other rows still need semantic review or native implementation (some may already have differently named equivalent operations). True 3D mesh rendering, layer-dependent effects, path morphing, tracking, temporal feedback, and text-specific operations need separate architecture and acceptance tests rather than flat pixel aliases.

## Native additions
- Perspective Page Curl (cylindrical-style page distortion, not a 3D mesh)
- Panorama Perspective View and Panorama Sphere Reorient (equirectangular remapping, independent FOV/pitch/roll; not full 3D scene editor)
- Pinch Bulge Lens
- Contour Isoline Trace and Engraved Halftone Lines
- Procedural Checker Weave and Procedural Grid Overlay
- Procedural Starfield Flight and Fractal Ridge Texture
- Radial Repeat Sector and Linear Repeat Strip

Every effect uses the existing native WGSL renderer and four bounded controls; zero intensity restores the source, opacity remains finite and unchanged, and temporal, wide- and odd-sized content, three independent non-amount knobs and 5 RGBA16F probe bindings per effect were tested. All 12 distinct host effects passed. Covers use the existing licensed local photo fixture, with 647 total static cards and 388 actual motion clips; 44 prior atlas pages retained (12 static + 32 motion). The new motion atlas is within the 200 KiB per-file and 7.2 MB total budget, runtime LRU remains 3 MiB, only on-demand playback decodes it. Exact baseline pages remain byte-identical. Host evidence is not Android proof.

No full ExoMotion/Alight Motion parity is claimed. Keep source attribution and existing AGPL and third-party notices. No new imported licensed assets.

## Follow-up family review (all 251 rows)

[Detailed family review CSV](exomotion-family-review-1.0.8.csv) lists source descriptor names, installed candidate IDs, actual manifest kinds/descriptions and parameter keys, and a conservative remaining-work classification. It is a planning crosswalk, not a parity certification:

- 12 host-tested independent implementations;
- 161 installed operation candidates with unverified reference equivalence;
- 6 native feature alternatives with unverified reference effect parity;
- 20 architecture gaps with partial alternatives, 50 architecture gaps without a verified counterpart, and 2 unmatched independent operations.

Exact 1.0.8 Android emulator proof later verified the new Procedural Grid Overlay being applied, a property-specific scale curve and the native rounded-rectangle shelf and Fill/Outline dialogs. No physical-device performance or full reference equivalence was measured.
