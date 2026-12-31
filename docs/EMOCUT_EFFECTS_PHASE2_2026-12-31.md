# EmoCut Studio effects expansion — December 31, 2026 (phase 2)

## Scope and audit

This update continues exact base commit c1ed62f3b50f9803ec9025c7508a4118e09abce7.
CapCut's proprietary, dynamic, account/region/platform-dependent catalogue does
not have a verifiably complete public effect database. The following official
public sources were reviewed December 31, 2026 for **functional families**;
we do not reproduce private shaders, packs, thumbnails, exact presets, or creator
templates. No catalogue parity, neural effect capability, or platform-wide
performance claim is inferred from those sources.

- [Controlled camera shake](https://www.capcut.com/features/how-to-add-camera-shake-in-capcut-capcut-workflow)
- [Public shake templates](https://www.capcut.com/explore/camera-shake-effect)
- [Flash effect and transition on one beat](https://www.capcut.com/resource/how-to-do-flash-effect-and-flash-transition-in-capcut)
- [Glitch and pixel distortion](https://www.capcut.com/resource/glitch-video-effect)
- [Public alternatives: Glitch, RGB Split, Zoom Shake, and AI effects](https://www.capcut.com/help/recommended-alternative-effects)
- [Motion blur as an editing tool](https://www.capcut.com/resource/master-motion-blur-in-photography)
- [Light leak without washing out the frame](https://www.capcut.com/features/how-to-add-a-light-leak-effect-capcut-workflow)
- [Light, glow and flare effects](https://www.capcut.com/explore/light-effects)
- [Deep glow effect through layered blur/mask/blend](https://www.capcut.com/resource/deep-glow-effect-glow-mask-capcut)

The first extension added optical, motion, lighting and texture families. The
remaining practical, user-visible gap was an editor-friendly set of
beat-conditioned positional shakes/tilts, separate glitch treatments, blur that
changes over time, and short localized light/dark accents rather than only a
constant preset. Ten independently authored native format-2 WGSL effects address
these families. All have an Amount control and three independently adjustable
secondary settings. Existing manifests are unmodified.

| ID (under capcraft namespace) | Function | Secondary controls | Sample bound (per pixel) |
|---|---|---|---|
| impact-jolt | Beat-local camera jolt with decaying directional shake, bounded overscan and five-tap exposure smear | BPM, phase, direction | 6 |
| spring-roll | Beat-local elastic camera tilt with aspect-aware crop compensation | BPM, phase, tilt angle | 2 |
| pixel-drop | Moving grid of localized rectangular corruption and quantized digital blocks | rate, block size, density | 2 |
| prism-scan | Animated chromatic fringe and displacement slit with soft light edge | rate, width, direction | 4 |
| orbit-focus | Moving geometric clear region; alpha-aware soft disk surrounding it | speed, clear radius, drift | 21 |
| zoom-smear | Beat-local radial exposure smear, decaying to a clean frame | BPM, phase, blur reach | 12 |
| corner-flash | Localized soft warm/cool light accent every other beat, no white screen replacement | BPM, phase, direction | 1 |
| shadow-accent | Soft dark-edge accent every other beat, no full black screen | BPM, phase, center protection | 1 |
| paper-fold | Moving crease warps geometry and adds light/shadow | speed, direction, width | 2 |
| neon-orbit | Two moving luminous contour arcs around the picture's perimeter | speed, width, hue | 1 |

The sample bound includes the initial original sample used for the zero branch;
the shader loops are fixed and bounded. Zero Amount short-circuits heavy work.
No video/image resource is downloaded, and no new inference model is required.
These effects are current-frame treatments; neither the shaking nor blurs read
earlier frames or provide optical-flow motion reconstruction. Orbit Focus
does not segment/track a subject. The bright/dark accents deliberately pulse
every other beat, with smooth ramp/decay and limited luminance modulation; that
is not a medical photosensitivity certification. Edit in moderation and preview
the actual export. No music was used.

## Counts and coverage

The input contains 266 native manifests, including the earlier ten original
effects; this update adds ten effect manifests with independent WGSL and fixture
files. New source total is **276**: 104 effects, 84 filters, 39 transitions and
49 audio packages. Existing effects and filters remain intact. The CSV inventory
contains all 276 entries. It is a source-level inventory; use native catalogue
discovery and export tests for device-specific evidence.

| Family | Prior native source | New independently authored variants |
|---|---|---|
| Camera motion and beat | Shake, camera shake transition, Beat Punch, Speed Rays, Pulse Ring, Echo Fan | Impact Jolt, Spring Roll, Zoom Smear |
| Distortion / pixel glitch | Glitch, glitch warp transition, RGB split transition, chromatic aberration, Fluted Glass | Pixel Drop, Prism Scan, Paper Fold |
| Optical blur | Directional Streak, motion blur, zoom blur, Focus Band | Orbit Focus, Zoom Smear |
| Flash and dark accents | Flash, flash in/out, light leak, flare, aurora | Corner Flash, Shadow Accent |
| Graphic lighting | Neon Edges, twinkle, Anamorphic Flare | Neon Orbit |

Remaining gaps include complete proprietary effect parity, advanced body/portrait
motion tracking, true temporal trails/optical flow, generative style transfer,
depth and object-specific lens effects, and verified premium Android rendering
behavior/performance. Those require their own implementation and device tests.

## Test and reproduction

Run:
    PYTHONPATH=<wgpu installation if not on sys.path> python scripts/preview-emocut-effects-phase2.py --out /tmp/emocut-phase2-preview

Python WGPU 0.30.0, NumPy and Pillow. This runs the actual original WGSL source
at portrait dimensions using a software OpenGL llvmpipe host GPU adapter.
It also checks landscape mixed-alpha RGBA16Float output.

Results from two successful passes:
- 10/10 shaders compiled and rendered.
- 10/10 visible pixel responses at default Amount and at maximum Amount.
- 10/10 exact zero Amount behavior (8-bit max pixel error 0).
- 30/30 non-Amount controls measured a pixel difference under alternate settings.
- 10/10 animated treatments measured a time-varying visual effect.
- Fully opaque source alpha was preserved; all landscape samples were finite and
  alpha stayed bounded on all ten effects.
- Five actual RGBA16Float centre-pixel probes per package (default/min/max,
  translucent zero, active settings on color) were pinned and rechecked, 50/50.
- All 20 new manifest and fixture TOML documents parsed strictly.

See emocut-effects-phase2-host-metrics.json for measured numeric results.
The optional generated contact sheet is synthetic, with no private photos or
third-party media, and shows maximum Amount at selected frames. This is not the
Android compositor. Android GPU driver compatibility, native package discovery,
preview/export parity, frame-time and thermal results must be tested separately.
