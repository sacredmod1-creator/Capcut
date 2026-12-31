# EmoCut Auto Edit Studio (offline)

Auto Edit makes **real native timeline edits** using the open project's main pictures and audio. It is a deterministic offline assistant, not a cloud generative model, a face-recognition model or a live trend feed. Choose Beat Cut, Cinematic, or Glow edit. All use the actual package catalogue, edit existing source clips, and produce editable keyframes, effects, and transitions.

## In the editor

1. Open a project containing 1–32 main-track photos or video clips, up to two minutes.
2. Tap **AI Studio → Smart edit** and choose a style. For Beat Cut, select an audible imported soundtrack (Auto chooses the longest active independent audio clip). Existing soundtrack audio is kept; if no music is on the timeline the director will not invent a beat.
3. For simple, unlinked, untouched still-photo montages, the optional timing step moves existing cuts to nearby actual audio onsets, within 700 ms and within each shot's safe bounds. New shot lengths remain contiguous, each at least 650 ms, and the main track's total duration is unchanged. Video, manually transformed pictures, text/overlays, detached audio and linked tracks disable timing changes.
4. Analyze and review the proposed shot timing, detected onset count, estimated BPM only if the measurements are regular, and effects/transition decisions. **Fit-safe beat pulses** default to scale keys between 0.97 and 1.0 over the engine's contain fit, on actual audio hits. For stronger punch zoom, enable the explicitly labelled option (may crop edges); a tempo-driven effect is used only when a regular tempo and nearby measured hits exist. If no audio is available, restrained visual movement and styles still work without claiming synchronization. Existing manual crop, rotation, position and keyframes are not overwritten. Existing effect parameters/transition selections are preserved. The built-in Auto Reframe panel remains separate for person-following model-assisted reframing.
5. Apply explicitly; the preview belongs to the exact native timeline revision. If the project changes, analyze again. The native Rust engine executes a single atomic Command::Batch via MobileSession::applyBatch; one Undo restores the previous edit. The app saves the project and warns if the save did not succeed.

No internet connection, media/music download, additional storage permissions, remote project writes or external content generation are needed. This director does not generate footage, narration or soundtrack files. Use your own imported source assets.

## Remote AI / MCP

Two project-scoped native tools added to the existing API:

- auto_edit_plan: project_id, style (beat_cut, cinematic, glow), optional audio_clip_id, retime_images (default true), strong_punch (default false).
  - Read-only timeline analysis using the same native detectBeats waveform analysis as the editor. Returns a plan_id, revision, timing/effect recommendations, detected onset times, and notes. It does not apply edits.
  - Keeps a single plan in the active connection, so an older ID is rejected after re-analysis.
- auto_edit_apply: project_id, revision, plan_id.
  - Requires the exact last plan ID and the same current revision. Accepts no arbitrary commands. Applies one native batch, saves, returns the new timeline and save status. Existing project_preview/project_export can then render/export the resulting actual project.

A plan can operate on at most 32 main clips / 120 seconds and has a hard command count bound. Existing source media remain in the project. The assistant may still use the existing individually revision-protected native tools to make human-directed edits.

## Verification

scripts/test-mcp-host.sh compiles and runs the actual JVM planner and MCP contract tests. Fixtures test a 128 BPM rhythm, exact contiguous cut timings, source-duration preservation, fit-safe pulse key alignment, opt-in stronger punch, existing manual framing and effect preservation, missing/irregular audio, unavailable packages, and stale/forged plan rejection. Native Rust Command::Batch already stages and commits all-or-nothing; native integration and physical phone rendering of this new feature require the Android build and on-device testing. Host tests are not proof of Android UI or actual media decoding.
