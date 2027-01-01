# Studio 1.0.7 motion-design primitives

Independent implementation informed by general, publicly documented effect families in the [Alight Motion Effects guide](https://guide.alightmotion.com/effects/) and [official feature overview](https://alightmotion.com/). No proprietary packages, source, templates, media, assets, or exact clone of that catalogue. The app retains its existing EmoCut identity and native pipeline.

## Audit and scope

| Publicly described family | Existing engine / additions this phase |
| --- | --- |
| Picture treatments | Previous native catalogue already includes exposure, color/contrast, pixelation, RGB split, blur, glow, grain, keying, mirror, simple kaleidoscope and distortions. Existing implementation quality varies by package; this audit is not feature-for-feature parity. |
| Spatial repeats | Adds adjustable orbital picture-card repeat, rotating true hexagonal cells, staggered image lattice, and picture cards along a procedural sine curve. |
| Space remapping | Adds polar-coordinate picture remapping and bounded Voronoi nearest-site mosaic. |
| Gradients, edge scans and symbolic overlays | Adds four-corner gradient, localized edge scanner and repeated animated hollow rectangle overlays. |
| Motion-inspired transforms | Adds piecewise continuous segment stretch and procedural figure-eight camera transform. Camera motion here is a single-image spatial transform, not an independent 3D camera. |
| Raster shadow | Adds directional luma-threshold shadow cast using bounded current-picture sampling; not vector extrude or genuine depth geometry. |
| Out of this pack's scope | Arbitrary custom paths and per-layer parenting, advanced editable vector/shape or text animation, true temporal frame effects (frame echo, time quantization, motion blur using adjacent time samples), and separate background/layer-sampling effects need their own engine-level features. None are simulated and marketed as exact replacements here. |

## New effects

Twelve separately authored animated format-2 WGSL video effects, each with four functional scalar controls: Amount, Speed, and two operator-specific controls (e.g. copy count/orbit spread). All are current-picture operators, preserve source alpha, use early identity for zero strength, and have bounded sampling. No project schema or export/compositor changes.

| Effect | Category | Controls | Distinct operator |
| --- | --- | --- | --- |
| Orbital Clone Array | Motion | Amount, Speed, Copies, Orbit spread | Repeats the current picture as a ring of rotating picture cards with adjustable copy count and orbit spread. |
| Honeycomb Rotation Relay | Split | Amount, Speed, Hex density, Tile rotation | A true staggered hexagonal lattice repeats the current picture, rotating adjacent cells independently. |
| Offset Lattice Array | Split | Amount, Speed, Columns, Tile gap | Repeated whole-image tiles move in alternating rows with configurable columns and tile gaps. |
| Sine Ribbon Parade | Motion | Amount, Speed, Ribbon copies, Wave height | Repeated picture cards travel along a procedural sine-wave ribbon, with independently adjustable count and wave height. |
| Polar Canvas Unwrap | Distort | Amount, Speed, Radial zoom, Spiral amount | Remaps picture coordinates into spinning concentric circular space, with independent radial zoom and spiral adjustment. |
| Voronoi Glass Etude | Stylize | Amount, Speed, Cell density, Site movement | Animated Voronoi cells resolve their actual nearest sites and sampled image colors, with a beveled glass seam. |
| Corner Gradient Compass | Light | Amount, Speed, Anchor balance, Palette strength | Four softly interpolated corner colors rotate across the picture as a continuous overlay, with balance and blend controls. |
| Edge Prism Scanner | Neon | Amount, Speed, Beam width, Edge gain | A diagonal scanner reveals sampled picture edges only inside its animated spectral beam. |
| Elastic Segment Track | Distort | Amount, Speed, Segment width, Stretch amount | A piecewise-continuous moving stretch segment changes local size while maintaining smooth image boundaries. |
| Figure Eight Camera Route | Motion | Amount, Speed, Route extent, Camera bank | A procedural figure-eight camera glide, with adjustable displacement and gentle banking. |
| Luma Shadow Cast | Stylize | Amount, Speed, Shadow length, Luma cutoff | Directional luma-threshold shadows use bounded offset picture samples; this is a spatial raster illusion, not vector extrusion. |
| Hollow Panel Constellation | Comics | Amount, Speed, Panel rows, Stroke thickness | Repeated animated hollow rectangles pulse and rotate independently over the current picture, with count and stroke controls. |

## Catalogue and previews

615 native package manifests: 365 video effects, 120 filters, 81 transitions and 49 audio. All 20 existing body looks retained. 462 ordinary visual effect/filter IDs and 81 transitions in the generated creator-template allowlists.

635 static and 376 genuine animated preview entries. Prior 623 static and 364 motion card coordinates and all 42 prior atlas image bytes are unchanged. Appended one independently packed static page and one motion page, preserving the 16-page static ceiling, 32-page motion ceiling and per-page 200,000 byte motion limit. Thumbnail caches are unchanged.

Static total 1,187,060 bytes, motion total 3,679,040 bytes. New cover images are actual shader renders from the existing licensed local portrait fixture; motion cards are ten actual renderer samples. No new external photo/artwork.

Minimum new static 8-bit average difference from its source image: 3.7833; minimum compressed motion change: 5.6928.

| New atlas | Bytes | SHA-256 |
| --- | ---: | --- |
| atlas_11.webp | 36,516 | `ce852535f8d579ddf4354ad55ade7458bf4b4b8220f8af892ab9a7b2cf628229` |
| motion_031.webp | 151,966 | `20bf921ca43137236d4a69809df96dd9ccf9d90cbec796658ed266203888097d` |

## Verification

12/12 host WebGPU shader tests passed, 60 pinned RGBA16F fixture probes, 36 independent non-intensity knob checks, all 66 pairwise distinct-preview comparisons (min mean difference 15.1129/255), exact zero amount in 8-bit fixture, finite landscape and odd-dimension RGBA16F frames with alpha preserved. Deterministic integer hashing, guarded angle at zero radius, nonzero denominators, fixed bounded loops for Voronoi (3×3 sites) and 7 picture samples for the raster cast. Existing native WGSL contract generated the actual covers and motion cards.

Host Mesa llvmpipe verification only. Native Rust package/pass integration is wired as an independent test target `studio_107_registry`; run it with the project's usual Rust toolchain before Android CI. Phone/Android FPS, actual physical performance, and the full runtime compositor are not claimed.

Reproduce with Python 3.11+, wgpu==0.30.0, Pillow, numpy:

```sh
python scripts/preview-studio-107-effects.py --out /tmp/studio107-shaders
python scripts/append-studio-107-covers.py --preview /tmp/studio107-covers
python tests/effects/test_latest_styles.py
python tests/effects/test_effect_covers.py
python scripts/test-motion-covers.py
python scripts/sync-template-catalog.py --check
python tests/templates/test_registry.py
python tests/templates/test_template_layout.py
cd src && cargo +1.93.1 test -p concat-effects --test studio_107_registry --locked -- --nocapture
```

Only regenerate expected probes with explicit `--write-fixtures` when deliberately changing shader output.
