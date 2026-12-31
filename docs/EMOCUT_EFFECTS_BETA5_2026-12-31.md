# EmoCut beta 5 independently authored effects

This extends the existing library without removing/replacing stable IDs. Public effect-family references only: [CapCut editing overview](https://www.capcut.com/resource/how-to-use-capcut), [native VFX categories](https://www.capcut.com/resource/add-free-vfx-effect), [effects and body effects](https://www.capcut.com/resource/capcut-effects-download), [particle effects](https://www.capcut.com/resource/particle-effects), [film texture](https://www.capcut.com/resource/dust-and-scratches-overlays), [public alternative effects guide](https://www.capcut.com/help/recommended-alternative-effects). We wrote independent WGSL source; no proprietary binaries/assets or private databases. The public sources describe effect families rather than a complete current catalog.

31 original native GPU effects, with 21 animated and 10 intentionally static. Each uses current-frame sampling, deterministic spatial/temporal math, an exact zero-intensity bypass, and three meaningful bounded secondary controls. Fixed loops, up to 9 source samples/pixel (most 1–3); no extra downloadable assets or models. Particles use at most 9 neighborhood iterations. No claim of AI imagery, body tracking, segmentation, true temporal datamoshing or optical flow, nor exact all-effects CapCut parity. Artistic treatments are shader approximations, not neural style transfer; folded cards are perspective-like shaders, not reconstructed 3D. 

| Effect | Family | What it does |
|---|---|---|
| Satin Diffusion | Lens | Soft highlight-selective optical diffusion from a nine-tap neighborhood. |
| Double Exposure | Lens | Spatial double exposure with offset, adjustable direction and translucent colored ghost. |
| Anamorphic Shear | Distort | Soft curved anamorphic horizontal displacement from the lower and upper frame. |
| Microlens Grid | Lens | Rows of convex lenticular lenses with local magnification and fine luminous cell edges. |
| Spectrum Diffusion | Lens | Rainbow spectrum bloom projected outward from bright source pixels, not channel translation. |
| Scope Overlay | Screen | Analogue camera viewfinder with corners, moving horizontal meter and target reticle. |
| Comic Panel | Comics | Three dynamic manga-inspired graphic panels from a single source, with slanted separators. |
| Instant Print | Retro | Original instant-photo frame with sliding photo crop and warm paper border. |
| Carousel Panels | Split | Animated horizontal photo carousel with inset side panels showing the same clip. |
| Folded Card | Distort | Perspective-like hinged card distortion and animated side shading. |
| Gouache Paper | Comics | Pigment-like neighborhood blending with subtle paper grain and stepped paint tones. |
| Risograph | Comics | Two offset ink plates with dot-screen texture and a paper-colored base. |
| Linen Print | Texture | Woven textile texture with alternating warp and weft threads. |
| Copper Relief | Texture | Directional emboss treatment with warm sculpted metal tones. |
| Paper Cut | Comics | Layered tonal cutout silhouette with displaced paper-like shadow edges. |
| Data Cells | Glitch | Displaced codec-style square blocks with deterministic stepping instead of temporal decoding. |
| Phosphor Mask | Screen | CRT-style RGB phosphor triads with rolling exposure interference. |
| Solar Trace | Color | Animated luminance threshold solarization crossing the tonal range. |
| Channel Tiles | Glitch | Channel-separation mosaic where each block uses an independent color sampling direction. |
| VHS Tracking | Retro | Slow traveling VCR tracking band with analog jitter and grain confined to the seam. |
| Window Caustics | Light | Moving water-like reflections with thin intersecting illuminated curves. |
| Moon Gobo | Light | Moving patterned light cast from an imaginary window, with adjustable bars and shadow direction. |
| Orbit Lantern | Light | Orbiting warm lantern glow reflected softly over the image. |
| Long Exposure Rays | Light | Image-derived bright radial streaks from a user-adjustable center orientation. |
| Silk Wave | Dreamy | Layered flowing satin light gradients with a smooth ribbon-like contour. |
| Prismatic Halo | Sparkle | Elliptical iridescent light ring orbiting the frame edges. |
| Meteor Rain | Nature | Slanted light streaks falling across the picture with animated trails. |
| Firefly Garden | Nature | Small warm breathing insect-like lights drifting with independently seeded phases. |
| Autumn Leaves | Nature | Procedural falling leaf silhouettes with a central vein and tilted motion. |
| Ice Crystals | Nature | Six-armed icy crystals drift and rotate in a procedural snow overlay. |
| Butterfly Drift | Nature | Stylized original butterfly silhouettes flap across the frame with two wing lobes. |
 
## Verification
Actual headless host WGSL compiled and rendered with WGPU 0.30.0 on Mesa llvmpipe OpenGL. 31 zero identity checks, 93 nonzero control response checks, 21 animated responses, opaque-alpha and finite floating-point mixed-alpha landscape checks, and 155 RGBA16Float fixtures generated then rechecked. Host tests use a synthetic original source card. The preview displays max-amount frames, not production output. Real Android device testing and export performance remain unverified.

Reproduce with `python -m pip install wgpu==0.30.0 pillow numpy` then `python scripts/preview-emocut-effects-beta5.py --out /tmp/emocut-beta5-preview`. 
