# EmoCut independently authored effects — phase 3

Public feature-family sources (not a proprietary catalog or assets): [effects overview](https://www.capcut.com/resource/video-effects-app), [particle effects](https://www.capcut.com/resource/particle-effects), [split-screen layouts](https://www.capcut.com/create/split-screen-effects-multi-frame-videos), [keyframe animation](https://www.capcut.com/tools/keyframe-animation). They describe customizable cinematic, animated, split-frame and particle effects. This phase implements new originals, not exact CapCut effect replicas or its complete dynamic catalog.

| Effect | Capability | Source reads max per pixel |
|---|---|---:|
| Film Perf | Moving analog reel holes and amber frame | 1 |
| Tile Reveal | Staggered tile openings from one clip | 2 |
| Star Glints | Luminance-gated diffraction twinkles | 10 |
| Dust Motes | Three procedural depth layers | 1 |
| Holo Ribbon | Moving colored luminous interference curves | 1 |
| Etch Hatch | Cross-hatched pencil illustration | 1 |
| Facet Glass | Moving triangular bevel/refraction | 2 |
| Rolling Scan | Localized animated rolling-shutter distortion | 3 |
| Heat Haze | Lower-frame atmospheric refractive distortion | 2 |
| Rose Confetti | Drifting stylized petals | 1 |

Each adds an amount and three functional bounded controls, retains the source alpha, and bypasses math at zero intensity. Loops have fixed limits (9 neighborhood checks for glints/petals; 3 dust layers). The synthetic test card is not user or copyrighted reference media. Etch Hatch is intentionally static; the other nine effects animate. These do not perform scene tracking, AI segmentation, actual 3D reconstruction, true temporal motion or source separation.

Validation: run `python -m pip install wgpu==0.30.0 pillow numpy` then `python scripts/preview-emocut-effects-phase3.py --out /tmp/emocut-phase3-preview`. Actual host WGSL on Mesa llvmpipe OpenGL; all ten compile and render. Ten exact-zero identities, all 30 extra controls measured, nine temporal responses, ten opaque alpha and mixed-alpha landscape tests passed. Fifty RGBA16Float fixture probes generated then rechecked. Host rendering does not establish physical Android performance or production export quality; real-device testing is pending. A complete CapCut parity claim cannot be supported by this implementation.
