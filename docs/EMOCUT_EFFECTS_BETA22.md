# Beta.22 full catalog cover refresh and new original effects

Reference: public CapCut effect categories
(https://www.capcut.com/resource/capcut-effects-download) and recommended
alternatives (https://www.capcut.com/help/recommended-alternative-effects);
no claim of complete proprietary catalog or copying proprietary assets.

20 new native presets: 16 animated video effects, 2 filters, 2 transitions.
587 total package manifests: 337 video effects, 120 filters, 81 transitions,
49 audio. Existing 20 body looks unchanged. 434 regular effect/filter IDs
and 81 transitions in template allowlists. Existing IDs retained; latest
twenty ranked first in New shelf.

Every previous static tile and motion strip was regenerated:
607 static cards (538 real native picture/title shader renders, 49 original
audio semantic waveform illustrations, 20 photo-based semantic body looks).
All 587 old static cards changed, minimum mean 8-bit change 5.7709;
all 330 old motion strips changed, minimum mean change 12.5447.
348 real moving shader cards (all prior 330 plus 18 newly moving ones,
including all 81 transitions); 70 static-only candidates stayed static,
zero rendering failures. All 1652 existing package files byte-identical.
10 static atlas WebP pages 1,111,558 bytes; 29 motion pages 3,358,940 bytes.
112px static tiles, 64 per page; 72px motion frames, 10 per strip,
200,000 bytes maximum per motion page, existing deferred decode maintained.

Original photo fixture uses existing licensed Andrea Musto Pexels asset
14506275 and its existing cutout, unchanged SHA256
c67e0362a9cf83dbe896afba90947ddafad5261ca2759206f7fd50052e488347.
Original category-specific teal/rose/amber/purple backgrounds, crop,
mirroring, and light sources provide meaningful native shader inputs.
Chroma-key fixtures use a green backdrop; title-only tools use original
transparent title glyphs so their actual rendering is represented.
Audio illustrations are semantic art, not signal analysis, and body
illustrations are actual photo cutout compositions demonstrating the
effect family, not evidence of automatic person-mask runtime output.
No generated person, additional external photo fetch or endorsement.

16/16 new animated WGSL shaders: 80 RGBA16F fixture probes, 32 speed/depth
control checks, 120 pairwise comparisons, finite landscape/alpha, zero
amount identity and time-dependent motion. 4/4 native filter/transition
pipelines: 12 probes, endpoint/identity and control/alpha checks. One
previous sparkle shader needed brighter studio lamp inputs to preserve
genuine detectable motion; after rerender, all 330 prior IDs pass. Full
static and motion packing tests pass; motion compressed pixel variation
pass for all 348; New shelf and template registry/allowlist checks pass.
Host Mesa llvmpipe render only: physical Android runtime unverified.

Reproduce: scripts/generate-effect-covers.py --strict --cache <cache>
and scripts/generate-motion-covers.py --strict --cache <cache>, with
host wgpu, Pillow, NumPy. Existing license and About unchanged.
