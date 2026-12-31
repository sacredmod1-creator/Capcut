# EmoCut Beta5 native styles
- Exact source baseline: /tmp/emocut-beta4-release, isolated copy.
- 10 original transitions: Luma Dissolve, Checker Flip, Brush Curtain, Letterbox Cut, Spiral Gate, Filmstrip Scroll, Tunnel Recede, Pulse Exposure, Kaleido Fold Cut, Soft Focus Swap.
- 10 original filters: Autumnal Amber, Midnight Indigo, Cherry Chrome, Ivory Lift, Festival Pop, Storm Cloud, Honey Film, Lagoon Glass, Newsprint Contrast, Split-Toned Coral.
- Every package contains format 2 manifest, original WGSL and three pinned RGBA16F probes (default/min/max). Transition fallback is explicit cross-fade for CPU-only rendering.
- Test script composes packages with the exact Rust source vertex, fragment, sampling and helper shader constants; draws on llvmpipe Mesa OpenGL (host software GPU). 20/20 compiled and rendered, verified endpoint equality/zero intensity identity, finite pixels/opaque alpha, slider response on original cards, intermediate changes, pairwise distinctness and 60 pinned probes.
- Actual Android native GPU compilation/export and hardware performance not tested. No proprietary assets, no CapCut parity assertion. Preview contact sheet is original test-card output, not an Android screenshot.
