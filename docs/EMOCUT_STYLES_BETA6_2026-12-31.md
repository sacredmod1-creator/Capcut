# EmoCut Beta6 original native transition and filter pack

- Exact base /tmp/emocut-beta5-release. No UI/signing changes, no external assets or proprietary CapCut database. 20 native style packages.
- New transitions (12): Beat Card Snap, Beat Split Glass, Beat Panels Punch, Beat Tilt Slam, Beat Neon Trace, Beat Photo Stack, Scanline Rush Cut, Orbit Gate Cut, Focus Pull Cut, Overlap Envelope, Exposure Negative Cut, Petal Reveal Cut.
- New filters (8): Cafe Amber, White Orchid, Ocean Afterglow, Ruby Night, Analog Cream, Iris Silver, Spring Leaf, Velvet Plum.
- All have actual independent WGSL algorithms, exposed working sliders, explicit transition fallback cross-fade, default/min/max native fixture probes, format 2 manifests. Beat-style names describe visual designs; they do not themselves detect audio.
- Host WebGPU compile/render: 20/20 and 60 pinned RGBA16F probes passed, including real native shader entry points/host constants, exact endpoints and near-endpoint continuity, zero intensity identity, parameter response, distinct rendered outputs, finite translucent/opaque alpha, and original synthetic test card preview. The contact sheet samples mid-transition: not a device screen or a full movement demo.
- Adapter: llvmpipe Mesa OpenGL (CPU software GPU). Native Android package build, physical device and actual exported clip not tested here. No claim of exact CapCut proprietary style parity.
