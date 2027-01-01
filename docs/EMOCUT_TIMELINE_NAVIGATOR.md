# Timeline navigator

Open the timer-shaped button on the editor playback bar, or **AI Studio > Timeline navigator** (also available on narrow screens). In fullscreen, tap the current-time label. It pauses playback before navigation.

**Precise time** accepts decimal seconds, MM:SS.mmm, or HH:MM:SS.mmm and rejects invalid or out-of-project values. Single-frame steps use the actual rational project frame rate, not a fixed 33/34 ms assumption, including fractional rates such as 29.97/59.94. Use Previous/Next cut to navigate real deduplicated clip boundaries, Start/End to jump to the project edges, and selected-clip/key controls to jump to their true timeline positions. End preview chooses the actual last frame; playing from a final frame does not accidentally restart the project before reaching its end.

**Find clips** provides a readable, scrollable list of real timeline clips, searchable by name or track type. Jump leaves the current selection intact; Select + jump opens that clip in the editor. Multi-select state is protected: the Select action is disabled until multi-select is closed. This is an accessible alternative to finding very small clips by dragging the custom timeline canvas.

The navigator calls the normal editor playhead and selection interfaces only. It does not cut, retime, overwrite, re-encode, or submit edits. No source, timeline revision, export data, or project preferences are modified. A native-start generation guard prevents a late asynchronous playback start from undoing a rapid Pause or scrub; native-play failure is surfaced instead of marking playback as successful.

Run `bash scripts/test-navigation-host.sh` for deterministic Kotlin tests of timecode parsing, exact fractional-frame math, final frame behavior, overflow bounds, edit/key navigation, clip index search, and pending-play cancellation. The actual Compose UI, screen reader behavior, native decoder and physical playback timing should still be checked on Android.
