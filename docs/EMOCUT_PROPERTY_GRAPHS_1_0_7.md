# Motion-design property graphs

Studio already supported customizable two-handle cubic timing curves. This
update makes the Graphs panel work per animated property instead of sharing
one easing choice across unrelated keys. It is an independent motion design
workflow informed by the public concept of per-property easing and not a copy
of another editor's implementation.

1. Add at least two keyframes for a property on a clip, and move the playhead
   between them.
2. Open Graphs. Choose Scale, Position X/Y, Rotation, Opacity, or another
   property for which the clip actually has two keyframes.
3. Apply a curve preset or drag the custom Bézier handles. Only the incoming
   segment of the selected property changes. The All properties choice applies
   a curve to each active property segment; tracks outside the playhead are
   unchanged.

If the playhead is exactly on an interior key, its incoming segment is edited;
at the first key its outgoing segment is used. Independent properties can have
different key times. Mixed curves are indicated instead of pretending a single
preset is selected. A missing track or out-of-range playhead does not add a
keyframe. Exact values and normalized key times remain unchanged. The native
batch is one undo operation.

The schema and native cubic easing behavior are unchanged. True stepped,
spring or multi-bounce curves would require additional engine support rather
than mislabeling a cubic curve. This is also not a complete layer parenting or
3D camera system.

Verification: 29 host planner checks (real keys, mixed curves, endpoints,
mask tracks and non-target isolation), plus the existing 41 timeline and
playback checks. The native project test
`motion_graph_property` verifies actual key/value/time preservation, save/reopen
and atomic undo; Android CI must pass. The emulator proof attempts two real
keyframes and the Scale-only Graphs selection/preset. Physical-phone performance
is not inferred from the host tests.
