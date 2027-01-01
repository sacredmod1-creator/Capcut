# Smart Edit review and soundtrack safety

This update preserves the existing native Smart Edit director. It does not generate music, download audio, or invent a beat grid. Actual source waveform rises are analyzed and mapped through clip in-point, constant playback speed, and timeline placement. A selected alternate source audio stream is passed to the engine's existing stream-specific waveform cache.

## Review

The setup shows eligible standalone and embedded sources, with their actual timeline spans. Automatic selection still prefers standalone audio; embedded sound is an explicit choice. The plan review displays real measured hit ticks, old cut spans, proposed spans, number of cuts moved, maximum shift and total picture duration. Every planned shot is reviewable; changed cuts show their old and new start. The plot is an edit plan, not an exported visual preview or synthetic waveform.

The detector now counts all measured inter-onset intervals when deciding confidence, including long/short unsuitable intervals; a few regular hits amid many long gaps do not falsely produce a confident tempo. Timing changes remain conservative: continuous untouched photo montage only; existing speed, transforms, keys, effects, transitions, manual timing metadata, short shots or linked visual/detached audio layers keep timing unchanged.

## Native apply safety

The previous main-track magnetic trim can move independent sound clips when model-level timeline linkage is enabled, even if the total sum of photo trims is zero. The native Smart Edit apply entry checks the expected revision while holding the session lock and validates generated command kinds and current main clip IDs. Picture timing changes must be bounded, continuous and total-duration preserving. Existing keys/effect chains/transitions may not be overwritten.

For safe photo-only retiming, the native wrapper adds SetTimelineLinkage(false), the reviewed operations, and restoration of the original linkage value to **the same atomic Batch**. The mobile global linkage preference is not changed. Because retiming refuses detached audio and non-audio followers, the mobile follower logic cannot move any independent soundtrack. The result remains one undoable edit. A stale, unsafe or unbalanced batch is rejected before mutation.

## Tests and limits

- scripts/test-mcp-host.sh includes planner checks and a host fixture for the native adapter's stream selection, trim mapping and revision-checked method contract.
- src/crates/capcraft-android/src/smart_edit.rs contains focused Rust tests of the actual concat-project model: reproduce the old soundtrack shift, verify no source changes after safe retime, exact picture cuts and linkage restoration, one undo restoring the entire original project, refusal of unsafe or unbalanced commands. Run with cargo test -p capcraft-android smart_edit::tests from src.
- The measured onset review is not a music-understanding neural AI, object tracker, face detection, multi-track mixing or a pixel render. Actual device Compose layout, media playback and native Android build/runtime still need CI/device verification.
