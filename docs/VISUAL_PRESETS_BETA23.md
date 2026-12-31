# Studio beta.23 custom visual presets

The public [CapCut recommended-alternative-effects guidance](https://www.capcut.com/help/recommended-alternative-effects)
mentions custom presets. Studio implements its own native visual preset workflow;
no CapCut code, private effect assets or cloud dependency is used.

## Phone workflow
1. Select a video or photo on the timeline. Open Effects or Filters.
2. Apply a built-in visual effect or filter. Adjust its parameters or strength.
3. Tap **Save preset** beneath the visual shelf or inside the effect Adjust panel.
   The current numeric parameters are read from the native selected clip chain
   on the serialized command dispatcher, after previously submitted slider edits.
4. Type a name and save. **My presets** shows personal effect/filter recipes
   of the current type, with the original/base effect cover and parameter summary.
5. Select another video or photo and tap **Apply** on the preset. Rename or delete
   from the personal list. Deleting a recipe never removes effects from existing clips.
6. **Recent** shows up to 24 recent selections per visual kind. Search supports
   ranked multi-term name/category/ID matches, including reversed term order and
   punctuation (e.g. “motion punch”, “3d zoom”, “black and white”).

The existing Adjust-only presets, Favorites, imported LUTs, New shelf and all
effect IDs/atlas artwork remain unchanged.

## Implementation
Versioned private SharedPreferences, maximum 80 recipes across effect and
filter shelves, names 1–48 characters, unique per shelf case-insensitively.
A recipe stores the built-in package ID, kind, unique record ID, name and
up to 16 finite validated numeric controls, including captured defaults.
It does not store media paths or clip IDs. Writes for save, rename and delete
are checked synchronous commits; recent selections are bounded preferences.
Missing installed effects and changed parameter schemas are shown unavailable
rather than producing incorrect native calls. Non-numeric/custom LUT/curve
parameters that cannot be represented by this picker are rejected on capture
instead of silently dropping data. Custom LUT imports and layer presets are
not included; only built-in visual effects and filters on video/image clips.

Apply re-reads the target clip's current serialized chain on the native command
dispatcher, checks exact installed package and parameter range/schema, then
sends one untagged updateClip command, creating one ordinary undo entry.
If unchanged no native mutation occurs. A current visual effect is updated
in place; otherwise it appends within the chain limit. Applying a filter
replaces the single visible filter while preserving all unrelated Adjust,
effects and other links, order and parameters. Duplicate instances of the
same visual effect are rejected to avoid ambiguous updates.

## Validation
Run bash scripts/test-visual-presets-host.sh; downloads the same SHA-256 pinned
Kotlin/JVM dependencies as existing MCP tests. Optional HOST_KOTLIN_DIR points
at an already verified dependency directory. Actual Kotlin JVM tests passed:
- captured defaults, detached snapshot, versioned disk encoding/decoding;
- existing effect update, append/reapply, single-filter replacement, other links;
- stale/missing schema, unsupported/invalid/nonfinite parameters, malformed or
  version-mismatched records, ambiguous duplicate instances, maximum chain size;
- naming bounds, case-insensitive duplicate rejection, rename/delete and roundtrip;
- multi-term ranked search, recent ordering, stale-ID filtering and bounded list.

This is host codec/chain/search verification of the functions used by the Android
picker. Physical Android persistence after process death, Compose layout,
native command undo and end-to-end user interaction are not device-tested.
