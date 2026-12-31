# Beta.15 reference effect audit and original implementations

Joshua supplied a screenshot of broad video-effect and transition names, plus
examples of Diamond Zoom, Negative Pixels/Strobe, Solar, HDR, Cross Split and
Background Swing. It is a visual feature reference; this independently authored
catalog uses original shaders and covers, not the proprietary effect assets.
Official public CapCut overview: https://www.capcut.com/resource/capcut-effects-download

| Reference | Already present | New in beta.15 / limits |
|---|---|---|
| Velocity | Speed panel has real speed curves (Montage/Hero/Bullet/etc.), Velocity Tilt, Beat Punch | Velocity Bend and Velocity Whip Smear: motion envelopes, not speed retiming; real velocity retiming is still in Speed > Curve |
| Motion blur | concat.motion-blur, zoom-blur, shutter-trail | Shutter Vector Blur, Whip Motion Blur Cut; spatial taps, not optical-flow reconstruction |
| 3D Zoom | perspective-swing, cube-viewport, beat-dolly | 3D Card Zoom (projective plane; not inferred 3D geometry), Diamond Zoom, Prism Dolly and Diamond Prism Zoom |
| Camera Shake | shake, impact-jolt, spring-roll | Camera Recoil Shake and Camera Side Wobble |
| Neon Edge Glow | capcraft.neon-edges, outline on auto-cutout | Neon Edge Spectrum and Neon Outline Pulse |
| Glitch and VHS | glitch, pixel-sort-ribbons, datamosh-cells, vhs, vhs-tracking | Analog Latch, Glitch Checker Collapse, VHS Head Switch, VHS Color Bleed, RGB Split Drift |
| Body Gaussian Blur | existing masked foreground sharp / Gaussian background | Gaussian body blur on existing automatic cutout lane |
| Face Mosaic | no confirmed face-tracking feature | Body mosaic treats entire segmented subject; not a face-tracker or privacy/anonymity guarantee |
| Phantom Face | no confirmed facial-landmark tracking | Phantom silhouette uses cutout and animated-look outline, not face-specific tracking |
| Zoom Blur/Flash/Fade/Slide | concat.zoom-blur-transition, capcraft.flash-zoom, fade-black/fade-white, concat.slide | original Diamond Zoom Cut, Cross Split Reveal and Whip Motion Blur Cut; existing basic flash/fade/slide retained |
| Glare II and Light Leak | concat.light-leak-transition, concat.light-leak-flash | Glare Sweep II, Rose Light Leak Cut, Soft Glare Sweep, Rose Light Leak |
| Teal Orange, Vintage, B&W, HSL | concat.teal-orange, vintage, mono, high-contrast-mono; eight-band Adjust > HSL, selective-hue-pop | Teal Orange Soft, Vintage Faded Print, fully monochrome Silver/Infrared Look, HSL Red/Blue/Warm isolation |
| Negative Pixels/Strobe | invert, color-neg-edge, exposure-negative-cut | Negative Pixels, Negative Chromatic Echo, Negative Strobe (Slow Pulse), Negative Pulse Cut, Negative Ring Echo. Negative pulses are eased and intentionally slow; do not guarantee photosensitivity safety |
| Solar | solar-trace | Solar Spectrum, Solar Luma Reveal |
| HDR | existing clarity, exposure/contrast tools | HDR Detail Breathe and HDR Tone Detail are artistic SDR local-contrast grades, not genuine HDR export/conversion |
| Cross Split | split-screen and mirrored panels | Cross Split, Cross Split Mirror, Cross Split Reveal |
| Background Swing | comparative subject/background looks | background swing uses person-cutout overlay over blurred swinging underlying frame; no clean background inpainting, original-person ghosting possible |

46 new native packages: 30 animated video effects, 8 filters, 8 transitions.
535 total manifests: 297 effects, 114 filters, 75 transitions, 49 audio. Plus 4
new body looks (20 total) built via the existing mask-powered two-layer path.
All existing identifiers retained. New presets appear on the existing New
shelf. Creator slot allowlists synchronized: 388 regular visual IDs, 75 transitions.

Host validation: 30/30 effect shaders passed amount=0 identity, 60 adjustable
speed/depth response tests, temporal visibility, alpha and landscape finite checks.
150 pinned RGBA16F fixture probes, 435 pairwise comparisons with closest mean
8bit pixel difference 7.0749. 16 additional native filter/transition pipelines
passed endpoint/zero identity, control response, alpha, near-end continuity and
48 pinned probes. Actual WGSL host renderer; llvmpipe software GPU, not Android.
All 38 new moving effects/transitions have generated motion previews.

555 static cards: 486 actual shader render, 49 audio semantic illustrations and
20 body semantic illustrations. 9 WebP atlas pages, 1,509,794 compressed bytes.
Static pages still 64 tiles at 112px each; validator now checks minimum packed
page count and hard cap 16. Total compressed static atlas remains below 2 MB.
302 genuine moving cards, 75 transitions; 26 bounded WebP pages, 4,296,292 bytes.
No shader cover/motion fallback errors. Existing deferred decode preserved.
Tests: atlas 4/4, recent styles 2/2, motion pixels and geometry, body-look wiring
and parameter schema, template registry HTTP workflow and allowlist consistency.
New native Rust body recipe test added; Android build and actual mask inference
on a phone remain to be verified. No claim of all CapCut proprietary effects.
