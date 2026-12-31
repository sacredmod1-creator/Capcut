# Beta.21 new native effects and portrait preview artwork

Visual benchmark: public official guidance on
[CapCut effect types](https://www.capcut.com/resource/capcut-effects-download)
and [recommended alternative effects](https://www.capcut.com/help/recommended-alternative-effects).
No complete public enumeration or licensed proprietary cover catalog was
available; this is an original implementation, not parity claims or private
assets.

32 new native manifests: 24 animated picture effects, 4 filters, 4 transitions.
567 total manifests (321 video effects, 118 filters, 79 transitions, 49 audio),
20 existing mask-based body looks unchanged. Existing effects still accessible.
The existing New shelf is ranked with this 32-item release first across video
effects, filters, transitions; then existing New IDs retain their order in
LatestStyleIds. All old presets, template IDs, and native package IDs retained;
creator-slot 416 regular visual effect/filter IDs and 79 transitions synced.

New styles cover:
- Petals, prism diamonds, stage spotlights, gold dust, rain and satin ribbons.
- Iris bokeh, rainbow prism halo, moving magnifier, depth-like focus strip.
- Spatial shutter, diagonal echo, lens-spin blur, displaced shadow frame.
- Analog film jam, glitch pixel ribbons, RGB roller, fractured mirrors, moving poster tiles.
- Silk folds, acrylic distortion, luma contour, neon trace and confetti rings.
- Four editorial color looks and four distinct two-input transitions.

Echoes, motion trails and shadow effects are original single-frame spatial
sampling, not optical flow, person-tracking, 3D depth inference, true
temporal frame accumulation or generative editing. The 20 existing body
looks are unaffected. No on-device performance result is claimed.

Actual portrait covers: the real licensed local Andrea Musto photograph
(Pexels 14506275, same existing approved hero cutout; exact verified source
SHA-256 c67e0362a9cf83dbe896afba90947ddafad5261ca2759206f7fd50052e488347).
Composited over original teal and rose studio-style backgrounds with alternate
crop and mirror framing; no generated human, new download, proprietary cover,
or endorsement. Photographic input is used only to showcase native shaders;
flat audio and body semantic thumbnails remain unchanged. Photo source credit
added alongside existing credits; code license and About UI unchanged.

The 32 portrait stills are actual native shader renders. 28 moving effects/
transitions have 10-frame sampled native motion, not artificial animation of
a still. Old 9 static and 26 motion atlas pages and all prior index entries
verified byte-for-byte unchanged; new page atlas_09 and motion_026/027/028
only. 587 static cards (518 native shader renders, 49 audio illustrations,
20 body illustrations), 10 pages, 1,585,690 compressed WebP bytes. 330
motion cards including all 79 transitions, 29 pages, 4,597,030 WebP bytes.
Maximum static tile 112 px, 64 tiles per full page. Maximum motion page
200,000 bytes, 72px per frame; prior deferred decode/lifecycle behavior retained.

Reproduce additions:
PYTHONPATH=<host dependencies> python scripts/extend-photo-covers-beta21.py --preview /tmp/portrait-preview
This appends or safely regenerates only these new dedicated atlas pages. Full
atlas generators also now recognize the new portrait-fixture IDs and verify
the source-photo hash, so future full regenerations retain this source.
Earlier page bytes are intentionally preserved by the incremental path.

Host tests: 24/24 video shader controls and 120 RGBA16F probes, 48 speed/depth
response checks, 276 pairwise preview comparisons (closest mean 8-bit difference
3.2465), finite landscape and alpha checks, amount zero identity and animation.
8/8 native filter/transition shader pipelines, 24 pinned probes, zero/endpoint
identity, control effect, near-end continuity, alpha and distinct output.
All 32 actual native picture cover renders and 28 animation strips passed
post-compression pixel validation; no failures. 4/4 atlas checks, 2/2 New shelf
checks, 330-motion atlas check, template allowlist and local HTTP registry test
pass. Host GPU is Mesa llvmpipe; Android compile/runtime remains unverified.
