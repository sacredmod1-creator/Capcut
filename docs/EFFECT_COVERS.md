# Original catalogue covers

The native effect, filter, transition, body and audio picker cards use self-contained WebP atlas assets. Each installed picture/transition package's cover is rendered from its actual WGSL, compiled with the native shader host contract extracted directly from concat-effects/src/shader.rs, an original deterministic illustrated reference image, manifest card settings and sampled times. Neutral defaults may use a representative bounded parameter value. Two different original illustrations depict the outgoing/incoming transition. Audio and body cards are original semantic illustrations, not captured output of the audio transform or person segmentation model. No CapCut assets or customer footage are included. The actual project still previews the effect on selection. Imported LUTs and any missing assets retain prior live-preview fallback.

Regenerate after changes to packaged effects, filters, transitions, audio, or body catalogue:
1. Install Python 3.11+, Pillow, NumPy, wgpu==0.30.0 (WebGPU adapter, including Mesa CPU).
2. Run python scripts/generate-effect-covers.py --strict --preview /tmp/emocut-cover-preview.
3. Run python tests/effects/test_effect_covers.py.
Optional --cache /tmp/emocut-cover-cache caches original intermediate tiles keyed on generator source, shader contract and manifest/shader bytes. The generated assets belong under the app's src/main/assets/effect_covers path. The JSON index tracks installed ID to atlas rectangle; pages are 8×8 tiles of 112 pixels. Assets are decoded off the main thread with a 12 MiB atlas-page LRU and 6 MiB tile LRU, avoiding repeated live GPU rendering during scrolling.

Desktop host WebGPU rendering proves each shader executes. It does not prove Android GPU performance, visual fidelity of every mobile preview, or device playback/export. Multi-pass covers draw full-size intermediate stages rather than modelling adaptive stage shrink; actual project rendering uses the native engine's normal stage resolution. The cover depicts an example, not an exact preview of the user's source.
