# EmoCut effects audit and independent extension (2026-12-31)

The commercial CapCut catalogue changes by build, region, platform, and downloaded
assets. Its complete, current mobile effect list and proprietary implementation are
not publicly enumerated, so this report does **not** claim CapCut parity.
The following official articles were reviewed on December 31, 2026 as functional
references for publicly described **effect families**, not as permission to copy
proprietary names, assets, shaders, or presets.

- [Effect categories and light effects](https://www.capcut.com/resource/capcut-effects-download)
- [Public VFX categories including nature, lens, light, split, distortion, and retro](https://www.capcut.com/resource/add-free-vfx-effect)
- [Frame and film-border editing](https://www.capcut.com/resource/how-to-add-a-frame-or-border-to-a-video)
- [Blur templates and lens effects](https://www.capcut.com/resource/capcut-blur-template)
- [Glitch effects](https://www.capcut.com/resource/glitch-effect-online)
- [Motion trail families](https://www.capcut.com/create/silhouette-duet-motion-trail)
- [Recommended AI effect alternatives](https://www.capcut.com/help/recommended-alternative-effects)
- [Recreating timing, motion and color from a reference](https://www.capcut.com/resource/how-to-add-effects-to-a-video)

## Native catalogue inventory

The exact input tree (fe7cf56) contains 256 manifests: 84 effects, 84 filters,
39 transitions, 49 audio packages. This extension adds ten actual native
WGSL video effects, preserving every input package and bringing source counts
to **266** (94 effects, 84 filters, 39 transitions, 49 audio packages).
Some effects act as dedicated tools (e.g. masking/keying); not every entry belongs
in the regular Effects shelf. A source count is not a guarantee that every
manifest was tested on Android. See native-effect-inventory.csv for all rows.

| Original effect | Category | Actual function and controls |
|---|---|---|
| Anamorphic Flare | Light | Localized glint, horizontal streak and optical reflection ghosts; amount, light position X/Y, warmth |
| Crystal Bokeh | Lens | Drifting soft hexagonal light discs; amount, speed, size, warmth |
| Speed Rays | Motion | Beat-timed radial lines with clear subject center; amount, BPM, phase, density |
| Pulse Ring | Motion | Beat-expanding ring with a localized refractive displacement; amount, BPM, phase, ring width |
| Focus Band | Blur | Alpha-aware tilt-shift-style softening outside a manually adjustable clear zone; amount, center, width, angle |
| Fluted Glass | Distort | Refracted glass ridges with moving seams; amount, number of columns, speed, angle |
| Film Gate | Retro | Graphic border with moving perforations and warm inner rim; amount, border size, speed, warmth |
| Aurora Veil | Light | Moving sea-green/violet light ribbons; amount, speed, coverage, tint |
| Echo Fan | Motion | Displaced current-frame exposures accent each beat; amount, BPM, phase, direction |
| Lens Dew | Nature | Moving refractive droplets with specular highlights; amount, speed, droplet size, density |

All new packages are independently written with no external visual or sound assets.
Echo Fan samples the current frame only; it is **not** a temporal motion trail.
Focus Band is a geometric band; it does **not** segment or detect a person.
Beat-based effects require the provided BPM and clip-relative phase; they do
not analyze audio inside the shader. No branded CapCut assets are included.

## Family-level coverage and gaps

| Public effect family | Existing and new native equivalents | Status |
|---|---|---|
| Lens / flare / light / sparkle | Glow, halation, light leak, light sweep, twinkle, Anamorphic Flare, Crystal Bokeh, Aurora Veil | Native source; new shaders host-rendered |
| Beat motion / distortion / glitch | Beat Punch, Directional Streak, Perspective Swing, motion blur, chromatic aberration, glitch warp, Speed Rays, Pulse Ring, Echo Fan, Fluted Glass | Native source; new shaders host-rendered; not a true temporal trail |
| Film / frame / texture / retro | Old Film, VHS, grain, letterbox, Film Gate | Native source; new shader host-rendered |
| Nature / decorative | Rain, snow, bubbles, embers, mist, Storm Bolt, Lens Dew | Native source; new shader host-rendered |
| Focus / softening / optical | Gaussian blur, zoom blur, fisheye, Focus Band | Native source; hand-placed focus only |
| Color / stylize / cartoon | Curves, adjust, color wheels, comic ink, monochrome, retro filters | Existing catalogue retained; neural style transfer not demonstrated |
| Transitions / speed / editing tools | 39 native transition manifests, clip and keyframe editing | Existing catalogue retained; not proprietary preset parity |
| AI body/portrait/sky replacement; auto tracking; generative styles | Requires model integration and target-specific validation | Not implemented by these ten shaders |
| True multi-frame trails/echo, optical flow, tracked 3D parallax | Requires frame-history/depth/motion infrastructure and validation | Not implemented by this extension |

## Test evidence

Run python scripts/preview-emocut-effects.py --out /tmp/emocut-effects-preview
with Python wgpu 0.30.0, Pillow and NumPy. All ten original shaders compiled and
rendered on the software OpenGL llvmpipe host adapter. All ten were exactly
pixel-identical at zero amount (8-bit). Each of 30 adjustable non-amount knobs
produced a measured pixel response. All nine animated effects changed over time;
Focus Band intentionally does not animate. Every effect preserved fully opaque
source alpha and produced finite values with bounded alpha on a mixed-alpha
landscape RGBA16Float test card. Forty flat-color RGBA16Float fixture probes
(default/min/max and zero on translucent color) were written from actual output
and rechecked on a second run, not fabricated.

emocut-effects-host-metrics.json records the per-effect measures and adapter.
The host harness contact sheet is generated from an original synthetic test
card, not a real person's photo or third-party artwork. Full Android catalogue
discovery, actual compositor preview/export parity, and device FPS/thermal
performance still require package build and on-phone tests.
