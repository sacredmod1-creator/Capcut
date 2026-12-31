# EmoCut beta 7 independently authored effects

This extends the existing library without removing/replacing stable IDs. Public effect-family references only: [CapCut editing overview](https://www.capcut.com/resource/how-to-use-capcut), [native VFX categories](https://www.capcut.com/resource/add-free-vfx-effect), [effects and body effects](https://www.capcut.com/resource/capcut-effects-download), [particle effects](https://www.capcut.com/resource/particle-effects), [film texture](https://www.capcut.com/resource/dust-and-scratches-overlays), [public alternative effects guide](https://www.capcut.com/help/recommended-alternative-effects), [flash technique](https://www.capcut.com/resource/how-to-do-flash-effect-and-flash-transition-in-capcut), [controlled glitch](https://www.capcut.com/features/how-to-make-a-glitch-effect-video-capcut-workflow), [fisheye mobile example](https://www.capcut.com/resource/fisheye-effect-iphone-capcut). We wrote independent WGSL source; no proprietary binaries/assets or private databases. The public sources describe effect families rather than a complete current catalog.

42 original native GPU effects, with 34 animated and 8 intentionally static. Each uses current-frame sampling, deterministic spatial/temporal math, an exact zero-intensity bypass, and three meaningful bounded secondary controls. Fixed loops, up to 13 source samples/pixel (Streaking Star; most 1–3); no extra downloadable assets or models. Procedural stained-glass cells use at most 9 neighborhood iterations. Six beat-oriented effects use an explicit adjustable BPM; no beat detector or optical flow is implied. No claim of AI imagery, body tracking, segmentation, true temporal datamoshing or optical flow, nor exact all-effects CapCut parity. Artistic treatments are shader approximations, not neural style transfer; panel effects sample one source clip only, not independent multi-track footage or reconstructed 3D. 

| Effect | Family | What it does |
|---|---|---|
| Beat Orbit Zoom | Zoom | Smooth beat-local off-axis zoom orbit with six-tap trailing smear. |
| Beat Shard Burst | Distort | Beat-driven radial triangulated shard offsets and returning highlights. |
| Beat Echo Outline | Motion | Pulsing spatial contour echoes derived from displaced image edges. |
| Beat Gold Curtain | Light | A beat-local diagonal gold veil sweeps across the image and decays. |
| Beat Mirror Crash | Split | Alternating horizontal mirror slices expand briefly on the beat. |
| Beat Tunnel Pulse | Motion | Three shrinking inset frames advance toward the viewer at each beat. |
| Ribbon Wrap | Distort | Curved vertical image ribbon with animated sinusoidal cylinder-like shading. |
| Cylinder Roll | Distort | An animated cylindrical projection with rounded sides and controlled edge shadow. |
| Cube Viewport | Motion | A two-face perspective cube-like current-frame projection with animated hinge. |
| Floating Diamond | Split | Rotating diamond-shaped inset on a softly tinted current-image background. |
| Folding Fan | Distort | Perspective-like accordion fan pleats that rotate and narrow in rhythm. |
| Receding Floor | Distort | Perspective tiled reflection plane beneath the current image; animated horizon. |
| Photo Contact Sheet | Film | Animated photographic contact sheet with repeated thumbnails and frame gutters. |
| Halation Ring | Lens | Current-frame local red-orange light bloom around bright dark transitions. |
| Streaking Star | Lens | Highlight-driven four-axis cinematic light rays with adjustable direction. |
| Hex Bokeh | Lens | Bright-pixel seeded hexagonal aperture-shaped light flecks, moving gently. |
| Light Vortex | Light | Spiraling luminous filament and subtle radial glow changing over time. |
| Polarized Glass | Lens | Moving refractive interference gradient with angular color and image contrast. |
| Barrel Edge Bloom | Lens | Lens-edge geometric distortion with broad edge bloom and controllable chroma tint. |
| Mirror Tube | Lens | Animated reflected tubular ribbon with interior optical displacement. |
| Selective Hue Pop | Stylize | Retain a selected hue while softly desaturating other colors. |
| Color Neg Edge | Stylize | Localized solar negative only around strong contours, with selectable edge color. |
| Pointillist | Comics | Small color-coded paint dots on a paper background from local source sampling. |
| Mosaic Stained Glass | Texture | Voronoi glass panes with weighted color centers and dark lead lines. |
| Crumpled Paper | Texture | Wrinkled paper shadow and highlight surface with moving illumination angle. |
| Engraved Lines | Comics | Dark engraving lines curve around source luminance contours. |
| Liquid Metal | Texture | Fluid metal-inspired surface based on edge intensity and animated reflected bands. |
| CRT Bend | Retro | Vintage rounded-screen optical projection with animated horizontal scan beam. |
| Raster Fold | Glitch | Alternating bent raster rows with stepped offsets and moving intensity. |
| Chromatic Shear | Glitch | Differential angled chroma displacement around alternating bright and dark strips. |
| Signal Lock | Screen | Animated analog signal acquisition bars and current-frame image jitter. |
| Night Vision Scope | Screen | Synthetic green night-vision treatment with visible moving screen noise; not real enhancement. |
| Shooting Stars | Space | Sparse sweeping star trails with long tapered tails and discrete bursts. |
| Lightning Field | Space | Procedural branching electric arcs within a slowly changing band. |
| Bubble Lens | Dreamy | Moving translucent bubbles that locally refract the source and cast a soft rim. |
| Petal Ribbon | Love | A flowing ribbon of heart-like petals concentrated around a sinuous path. |
| Rain Window Rivulets | Nature | Elongated refractive water droplets crawl down a virtual window. |
| Floating Lotus | Nature | Slow-moving original layered lotus blossom forms with six petals. |
| Glowing Orbs | Dreamy | Large soft translucent iridescent orbs drifting across several image regions. |
| Sunbeam Dust | Light | Directional volumetric-looking sunbeam gradient carries moving floating specks. |
| Moving Spark Curtain | Sparkle | Rows of suspended glitter descend and twinkle independently. |
| Volumetric Fog Bands | Nature | Layered winding fog band approximation in three procedural depth layers. |
 
## Verification
Actual headless host WGSL compiled and rendered with WGPU 0.30.0 on Mesa llvmpipe OpenGL. 42 zero identity checks, 126 nonzero control response checks, 34 animated responses, opaque-alpha and finite floating-point mixed-alpha landscape checks, and 210 RGBA16Float fixtures generated then rechecked. Host tests use a synthetic original source card. All 861 pairwise comparisons of the 42 max-amount preview frames are tested for distinct image output (nonzero mean difference greater than 0.10 on the 8-bit synthetic card). This does not prove visual uniqueness on arbitrary media. The preview displays max-amount frames, not production output. Real Android device testing and export performance remain unverified.

Reproduce with `python -m pip install wgpu==0.30.0 pillow numpy` then `python scripts/preview-emocut-effects-beta7.py --out /tmp/emocut-beta7-preview`. 
