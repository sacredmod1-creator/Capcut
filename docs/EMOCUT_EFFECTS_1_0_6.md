# Studio 1.0.6 original effect expansion

Public reference families: [CapCut alternative effects](https://www.capcut.com/help/recommended-alternative-effects), [video effects](https://www.capcut.com/resource/video-effects-app), [overlay effects](https://www.capcut.com/resource/free-video-overlay-effects). These are independent, free EmoCut implementations inspired by general effect families. No proprietary effect source, cover art, template packages or subscription assets were imported, and this is not a claim of the complete CapCut catalogue.

Adds sixteen independently authored, animated format-2 WGSL video effects, not renamed existing looks. All expose bounded amount, speed and depth controls, preserve source alpha, and avoid unbounded texture loops. Existing effect IDs, renderer/export path, package schema and project format are unchanged. The latest-shelf rank and all three creator-template visual allowlists include the new effects.

| New effect | Family | Distinct shader operation |
| --- | --- | --- |
| Prism Gyroscope | Motion | Rotating elliptical optical ring bends and splits RGB along its luminous rim. |
| Echo Zoom Stack | Zoom | Four nested editorial zoom windows slide on a rhythmic camera punch. |
| Glitch Packet Cascade | Glitch | Descending displaced picture blocks with intermittent RGB carrier lines. |
| Digital Bitplane Scan | Glitch | A travelling quantization scanner exposes color bitplanes and digital grid lines. |
| Magnetic Ribbon Twist | Distort | Flowing vertical ribbon deformation with glancing metallic seam light. |
| Cinematic Prism Curtain | Light | Moving diagonal glass channels with caustic color accents and translucent shadow. |
| Super 16 Splice | Retro | Vintage split film exposure with animated splice band, grain and offset image registration. |
| Film Chemistry Bloom | Film | Organic red-and-gold chemistry blooms advance with softly textured edges. |
| Lenticular Gold Flare | Lens | Orbiting elongated lens flare with highlight ghosts and warm star streaks. |
| Spectral Gobo Dance | Light | Rotating multi-window projection casts discrete colored beams and soft shadows. |
| Ink Wash Tide | Stylize | A flowing pigment wash posterizes tonal layers while revealing paper-fiber highlights. |
| Paper Collage Rip | Texture | A shifting torn collage edge with folded shadow and off-register printed image. |
| Holographic Mesh Fold | Neon | Warped translucent mesh with chromatic grid seams and depth-shaded folds. |
| Aurora Spectrum Fog | Dreamy | Layered flowing atmospheric ribbons add colored soft-light drift. |
| Chrome Tunnel Sweep | Space | Perspective tunnel bars follow accelerated depth with metallic reflection bands. |
| Fresnel Orbit Lens | Lens | An off-axis optical lens with stepped concentric facets and colored refraction. |

## Catalogue and previews

603 installed package manifests: 353 video effects, 120 filters, 81 transitions, 49 audio. Existing 20 body looks remain unchanged. 450 ordinary effect/filter IDs and 81 transition IDs in the generated template allowlists.

623 static cover entries and 364 genuinely moving preview entries. All 607 previous static and 348 previous motion index coordinates and their original image bytes are preserved. Appended only one compact static atlas (atlas_10.webp) plus two motion atlas pages (motion_029.webp and motion_030.webp). Static total 1,150,544 bytes, motion total 3,527,074 bytes; page bounds and compressed motion validation pass. No existing card was recompressed.

All sixteen new static and motion thumbnails come from the actual shader under its native picture host contract, using existing licensed local portrait photo fixtures; no additional media fetching or fake cover. Ten rendered frames per moving card. Minimum 8-bit mean static change vs its input is 3.9059; minimum compressed temporal change is 8.4477.

| Appended atlas | Bytes | SHA-256 |
| --- | ---: | --- |
| atlas_10.webp | 38986 | `e84936b889a7f414e0c665b1d3238d0b756363d310dbe36e1fcbb2e15f197801` |
| motion_029.webp | 121238 | `52426b16b7fc95a51f116d3ace52f598bffaf61f09490ad68f404f4a1448ab0f` |
| motion_030.webp | 46896 | `cc26e8bc6bbdd421f03889969f1262965e47aec1bade57805255f3a8e0431243` |

## Verification

16/16 WGSL pipelines passed host GPU render and regression checks, including 80 pinned RGBA16F probes, 32 speed/depth response checks, exact zero-amount identity, finite RGBA16F landscape/partial-alpha test, temporal response and all 120 pairwise differences on the original synthetic fixture. Closest pair on that fixture differed by 5.4817 mean 8-bit pixel units. Integer hashing and guarded zero-angle, nonnegative power bases and positive denominators avoid known shader portability hazards.

Host uses Mesa llvmpipe; the actual Android build and runtime smoke testing are separate. No on-device FPS or frame rate claim. The visual cover and motion verification used the existing native host WGSL contract; the lightweight fixture runner is an additional headless GPU regression, not a complete Android compositor test.

Reproduce with Python 3.11+, wgpu==0.30.0, numpy and Pillow:

```sh
python scripts/preview-studio-106-effects.py --out /tmp/studio106-shaders
python scripts/append-studio-106-covers.py --preview /tmp/studio106-covers
python tests/effects/test_latest_styles.py
python tests/effects/test_effect_covers.py
python scripts/test-motion-covers.py
python scripts/sync-template-catalog.py --check
python tests/templates/test_registry.py
python tests/templates/test_template_layout.py
```

Only run fixture regeneration with explicit `--write-fixtures` when deliberately changing the shader expected outputs.
