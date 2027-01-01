# Editable motion-design shapes

The native shape library is expanded from eleven stored figures (nine selectable) to **23 editable figures**, all selectable in the editor's **Stickers → Shapes** shelf. Twelve original vector silhouettes are new. Parallelogram and trapezoid already existed in the engine and are now available in the picker. Former decorative pictures remain available under **Marks**; their existing identifiers and favourites are retained.

## Original additions

Rounded Rectangle, Ellipse, Pentagon, Octagon, Chevron, Block Arrow, Plus, Crescent, Ring, Sparkle, Lightning and Speech Bubble. These are ordinary geometric forms designed using normalized coordinates and cubic curves, not imported Alight Motion artwork. The public [Alight Motion effects guide](https://guide.alightmotion.com/effects/raster-extrude) describes shape layers and vector drawing as useful building blocks for motion graphics. This update supplies general-purpose building blocks using EmoCut's own renderer; it is not a complete AM clone.

## Native editing and accessibility

- Adds native shape clips without media or generated raster assets in the saved document. Shape type, size, fill, outline color and thickness persist. Existing transform and keyframe controls continue to work for positioning, rotation, opacity, scale and stretch.
- Shape Style supports fill or outline alone. Ring and crescent genuinely have transparent regions rather than simulated holes using a background color.
- Native Rust and Compose tile paths are generated from the same checked-in normalized geometry file. The picker displays readable labels and accessibility descriptions; multiword search resolves names such as “Rounded Rectangle” and “Speech Bubble”. Tap adds a native shape, long press still favourites.
- MCP layer_add exposes all 23 native IDs plus the previous rectangle alias, explicitly mapped to square. Unknown kinds fail the schema before entering the handler. Existing scope, revision and validation checks remain unchanged.
- Shape geometry is deliberately fixed and bounded (at most 20 path commands per new silhouette); no texture downloads, full-resolution atlases or additional GPU passes. Existing cached shape painting is retained. This implementation does not introduce an arbitrary vector-path editor, vertex handles, polygon side count, shape-specific roundness controls, path morphing, vector import or independent AM timeline/effect compatibility.

## Reproduce checks

From repository root:

```sh
python3 scripts/generate-motion-shapes.py --check
python3 tests/ui/test_motion_shapes.py
bash scripts/test-mcp-host.sh
cd src
cargo test --locked -p concat-project -p concat-text
```

The native test can optionally encode live transparent PNG pixels for all 23 figures directly from the Rust renderer:

```sh
EMOCUT_SHAPE_PROOF_DIR=/tmp/emocut-shape-proof cargo test --locked -p concat-text --test motion_shapes
```

Native regression checks distinct silhouettes, transparency and ring hole, partial alpha, outline-only painting and different canvas aspect ratios. Project regression checks style editing, undo/redo, persisted transforms and interpolated scale keys, no required media, and future-kind fallback. The geometry parity gate checks every model/family mapping and the MCP schema. The HTTP host test exercises argument validation and exactly-once dispatch for all offered IDs. Android Compose layout and full preview/export in a real device are separate acceptance tests; host results do not assert device FPS.
