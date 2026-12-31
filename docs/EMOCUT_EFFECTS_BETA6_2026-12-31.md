# EmoCut beta 6 independently authored effects

This extends the existing library without removing/replacing stable IDs. Public effect-family references only: [CapCut editing overview](https://www.capcut.com/resource/how-to-use-capcut), [native VFX categories](https://www.capcut.com/resource/add-free-vfx-effect), [effects and body effects](https://www.capcut.com/resource/capcut-effects-download), [particle effects](https://www.capcut.com/resource/particle-effects), [film texture](https://www.capcut.com/resource/dust-and-scratches-overlays), [public alternative effects guide](https://www.capcut.com/help/recommended-alternative-effects), [flash technique](https://www.capcut.com/resource/how-to-do-flash-effect-and-flash-transition-in-capcut), [controlled glitch](https://www.capcut.com/features/how-to-make-a-glitch-effect-video-capcut-workflow), [fisheye mobile example](https://www.capcut.com/resource/fisheye-effect-iphone-capcut). We wrote independent WGSL source; no proprietary binaries/assets or private databases. The public sources describe effect families rather than a complete current catalog.

38 original native GPU effects, with 28 animated and 10 intentionally static. Each uses current-frame sampling, deterministic spatial/temporal math, an exact zero-intensity bypass, and three meaningful bounded secondary controls. Fixed loops, up to 9 source samples/pixel (most 1–3); no extra downloadable assets or models. Procedural cellular foam uses at most 9 neighborhood iterations. Six beat-oriented effects use an explicit adjustable BPM; no beat detector or optical flow is implied. No claim of AI imagery, body tracking, segmentation, true temporal datamoshing or optical flow, nor exact all-effects CapCut parity. Artistic treatments are shader approximations, not neural style transfer; panel effects sample one source clip only, not independent multi-track footage or reconstructed 3D. 

| Effect | Family | What it does |
|---|---|---|
| Beat Snap Turn | Motion | Damped beat-timed angular snap with perspective-safe overscan. |
| Beat Lens Squeeze | Motion | A beat-driven anisotropic lens squash with adjustable center axis. |
| Beat Dolly | Zoom | Off-center accelerating camera dolly with single-beat breathing recovery. |
| Shutter Trail | Blur | Six current-frame echo silhouettes along a rapidly decaying beat-directional streak. |
| Beat Iris Vignette | Lens | Musical dark iris that breathes inward from the frame edges without a full frame flash. |
| Beat Color Stamp | Stylize | Brief posterized accent and selective colored highlight on each beat. |
| Tilt Miniature | Blur | Tilt-shift miniature look with a sharply preserved center stripe and six-tap depth blur. |
| Macro Loupe | Lens | A moving circular optical magnifier with smooth glass refraction at its rim. |
| Anamorphic Bars | Lens | Moving optical gradient bars inspired by wide anamorphic flare streaking. |
| Rectilinear Dewarp | Lens | Adjustable pincushion correction around an offset optical center. |
| Anamorphic Focus | Blur | Bokeh-like elliptical depth blur outside an oval focus field, without AI tracking. |
| Split Diopter | Lens | Two separate sharp focal circles with defocus in the intervening space. |
| Radial Shutter | Motion | Rotating overlapping radial shutters that open and close in a smooth cycle. |
| Sliced Mirror | Split | Alternate angled mirror ribbons with animated relative sampling offset. |
| Triad Triptych | Split | Three color-tinted inset views from the same clip, animated lateral parallax. |
| Frame Stack | Split | Nested picture-in-picture frames from the current image, sliding with depth. |
| Corner Mosaic | Split | Four rearranged source quadrants with shifting animated corner positioning. |
| Cyanotype | Texture | Blueprint-like cyanotype using source tones and adjustable paper microtexture. |
| Woodcut Print | Comics | Carved print streaks gated by local contrast and luminance. |
| Pastel Chalk | Texture | Soft pastel pigment grain with color quantization and chalk-like edge lift. |
| Watercolor Wash | Comics | Edge-aware current-frame pigment spread with turbulent paper-like variation. |
| Stained Pigment | Texture | Flowing pigment stains with nonlinear edge accumulation. |
| Graphite Sketch | Comics | Sobel-like dark graphite contours with shaded paper tones. |
| Thermal Palette | Stylize | False infrared-style heat palette mapped from luminance, not a thermal sensor. |
| Oscilloscope | Screen | Animated synthetic wave trace and luminous phosphor grid; not audio analysis. |
| Interlace Break | Glitch | Alternating interlaced scanline displacement with smooth time varying jitter. |
| Pixel Sort Ribbons | Glitch | Pseudo pixel-sort ribbons using strongest-luminance nearby samples, no global sorting. |
| Screen Tear | Glitch | Animated angled tearing seam with reversible displacement and exposed dark pixels. |
| Signal Snow | Screen | Animated analog snow noise confined to lower luminance range and moving band. |
| Sequin Rain | Celebrate | Falling rotating diamond sequins with independently seeded tint and sparkle. |
| Lantern Sparks | Sparkle | Rising starbursts and elongated warm lantern spark trails. |
| Rainbow Sunburst | Party | Rotating pastel fan rays from a movable image center. |
| Angel Dust | Dreamy | Gentle floating ribbon feathers with highlight shimmer. |
| Cherry Blossom | Nature | Procedural five-petal blossom forms slowly falling and rotating. |
| Ocean Foam | Nature | Moving foamy cell boundaries with water-like reflected refraction. |
| Aurora Horizon | Space | Layered moving aurora columns concentrated toward the upper half. |
| Moving Cloudlight | Light | Soft wandering cloud shadow pattern with a sunlit warm edge. |
| Lantern Paper | Light | Soft honey-colored paper screen cells with projected shimmering light. |
 
## Verification
Actual headless host WGSL compiled and rendered with WGPU 0.30.0 on Mesa llvmpipe OpenGL. 38 zero identity checks, 114 nonzero control response checks, 28 animated responses, opaque-alpha and finite floating-point mixed-alpha landscape checks, and 190 RGBA16Float fixtures generated then rechecked. Host tests use a synthetic original source card. The preview displays max-amount frames, not production output. Real Android device testing and export performance remain unverified.

Reproduce with `python -m pip install wgpu==0.30.0 pillow numpy` then `python scripts/preview-emocut-effects-beta6.py --out /tmp/emocut-beta6-preview`. 
