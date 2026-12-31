# Original beat-edit and cinematic effects extension

Feature direction: publicly documented CapCut 2026 mobile effects families,
not copied shaders or exact proprietary presets. CapCut's catalog varies by
release, region and downloads; complete parity is not yet established.

Reviewed official references:
- https://www.capcut.com/help/capcut-transitions
- https://www.capcut.com/resource/how-to-do-velocity-on-capcut-and-make-your-videos-pop
- https://www.capcut.com/resource/capcut-3d-zoom
- https://www.capcut.com/resource/particle-effects
- https://www.capcut.com/resource/motion-blur-effect

Six independently implemented native format-2 WGSL packages:

| Name | Adjustable controls | Purpose |
| --- | --- | --- |
| Beat Punch | Amount, BPM, phase | Damped zoom/kick rhythmic motion; match to imported beat markers manually |
| Directional Streak | Amount, angle | Alpha-aware directional 9-tap exposure blur |
| Storm Bolt | Amount, speed, width | Localized jagged blue lightning and branch |
| Mist Drift | Amount, speed, height | Smooth procedural moving fog |
| Floating Embers | Amount, speed, size | Animated warm light particles |
| Perspective Swing | Amount, speed | Shallow card-style 2.5D perspective motion, not AI subject depth |

All use the existing native package loader and compositor, not new static
thumbnails or a mock effects menu. Zero amount returns the original sample.
The two procedural particle effects use the original engine's stable hash.
Fixtures include min/default/max half-float probe outputs from a host harness.

Host verification: six of six shaders compiled and rendered via Python wgpu
0.30.0 on software OpenGL llvmpipe. Each visibly changed the original test
card at nonzero strength; zero amount was pixel-identical at 8-bit precision;
five animated effects changed across two time samples; the directional blur
is intentionally fixed in time. See scripts/preview-added-effects.py and
docs/beat-effects-host-metrics.json. The source card was generated, no user
photos or protected footage included.

The full Android build, actual native package catalogue, preview/export parity,
mobile performance, and a complete 2026 CapCut effect-by-effect audit remain
unverified. The original 250 source packages are preserved; 256 manifests now
exist in the extension. Further candidates include depth-based segmentation
zoom, temporal trails, more masked body/AI effects, and additional transitions.
