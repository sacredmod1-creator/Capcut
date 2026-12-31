# EmoCut Studio 0.0.8-beta

This is a native Android/Rust editor update, not a CapCut clone with copied
assets. The existing editable project format, package identity, render/export
engine and temporary Cloudflare connection remain intact. License and
corresponding source are available inside About EmoCut.

## Studio workflow and visual refresh

The editor's AI Studio control groups Smart Edit, Templates, and the existing
private assistant connection. On narrow screens the label becomes AI. The
editor uses midnight surfaces, violet-to-rose action buttons, colour-coded
tools, selected transition badges, and a violet playhead. The effects shelf has
a curated Featured mode, All, search, favorites, and a non-destructive stack
for clip effects. Selecting a second effect preserves previous effects and
their parameters; removing removes just the selected effect. Up to 16
effect-chain entries per clip are permitted by this shelf to bound playback cost.
The subject/body effects panel also offers six new independent looks composed
using the engine's existing segmentation path. That path may download a model
on first explicit use; it is not a new face/pose generator.

## Publicly documented feature direction

Official CapCut documentation reviewed December 31, 2026:
- https://www.capcut.com/help/auto-cut-in-capcut
- https://www.capcut.com/resource/can-ai-edit-a-video-for-me-in-capcut
- https://www.capcut.com/resource/capcut-autocut
- https://www.capcut.com/resource/ai-effect
- https://www.capcut.com/resource/how-to-add-effects-to-a-video
- https://www.capcut.com/tools/edit-templates

These describe editable automatic cuts, soundtrack/beat synchronization, timed
transitions/effects, replaceable media in templates and body/portrait effects.
They do not enumerate every region-specific or downloaded proprietary preset.
EmoCut implements independent equivalents where supported; no exact complete
CapCut parity is asserted. See EMOCUT_EFFECTS_AUDIT_2026-12-31.md for inventory
and host shader evidence.

## Acceptance

- 266 shader/filter/transition/audio package manifests total (94 video
  effects, 84 filters, 39 transitions, 49 audio). Ten new video shaders passed
  direct host rendering, neutral identity and parameter-response checks.
- Six new body looks bring the existing subject-separated looks to sixteen.
  The manifest gate verifies all 30 linked effects and parameter ranges,
  but does not measure segmentation quality on a phone.
- The automatic editor must use the current project revision, keep the
  original media and soundtrack, preview its proposed actions, and apply an
  undoable native edit batch rather than pretend a render is editable.
- Only an explicit publish can make a reusable, media-free template public.
  The community service needs an actual configured HTTPS deployment.
- On Android test a synthetic or authorized four-photo montage with supplied
  128 BPM soundtrack: analyze, inspect suggested beats, apply, preview, save,
  reopen, export a full MP4 with audio. Recheck clip count, duration, audio
  and beat timing; verify Undo restores the previous timeline. Try a no-audio
  control and an edit from an old revision that must be rejected.
- Prior EmoCut 0.0.7-beta-series live test established remote MCP discovery
  (37 tools), actual effect preview changes, revision-safe editing, and a
  20-second 638×480, 30fps actual Android MP4 with source audio correlation
  0.995 and no measured sample lag. That evidence does NOT validate the new
  Studio features, all effects, or every device.
