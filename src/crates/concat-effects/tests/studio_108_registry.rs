// SPDX-License-Identifier: AGPL-3.0-or-later
//! Native catalogue and shader-pass construction integration for the independent
//! Studio motion-design primitives. GPU pixels are probed by the host fixture runner.
use concat_effects::{Catalogue, Kind};
use concat_project::model::AppliedFilter;

const EXPECTED: &[(&str, &[&str])] = &[
    ("capcraft.perspective-page-curl", &["amount", "speed", "curl", "angle"]),
    ("capcraft.panorama-perspective-view", &["amount", "speed", "fov", "pitch"]),
    ("capcraft.panorama-sphere-reorient", &["amount", "speed", "pitch", "roll"]),
    ("capcraft.pinch-bulge-lens", &["amount", "speed", "radius", "power"]),
    ("capcraft.contour-isoline-trace", &["amount", "speed", "levels", "width"]),
    ("capcraft.engraved-halftone-lines", &["amount", "speed", "density", "angle"]),
    ("capcraft.procedural-checker-weave", &["amount", "speed", "cells", "angle"]),
    ("capcraft.procedural-grid-overlay", &["amount", "speed", "cells", "stroke"]),
    ("capcraft.procedural-starfield-flight", &["amount", "speed", "density", "size"]),
    ("capcraft.fractal-ridge-texture", &["amount", "speed", "scale", "contrast"]),
    ("capcraft.radial-repeat-sector", &["amount", "speed", "copies", "zoom"]),
    ("capcraft.linear-repeat-strip", &["amount", "speed", "copies", "angle"]),
];

#[test]
fn reference_expansion_primitives_create_renderer_passes() {
    let catalogue = Catalogue::builtin();
    let mut keys = std::collections::BTreeSet::new();
    for &(id, fields) in EXPECTED {
        let pkg = catalogue.get(id).unwrap_or_else(|| panic!("missing built-in {id}"));
        assert_eq!(pkg.id(), id);
        assert_eq!(pkg.kind(), Kind::Effect);
        assert!(pkg.shader().is_some(), "{id}: missing GPU program");
        assert_eq!(
            pkg.manifest.params.iter().map(|p| p.key.as_str()).collect::<Vec<_>>(),
            fields,
            "{id}: exact four knobs"
        );
        let applied = AppliedFilter::new(id);
        let passes = catalogue.shader_passes(&[applied], None);
        assert_eq!(passes.len(), 1, "{id}: not rendered");
        let pass = &passes[0];
        assert_eq!(pass.package.as_str(), id);
        assert!(pass.source.contains("fn effect("), "{id}: shader entrypoint");
        assert!(pass.params.len() >= 16, "{id}: uniform buffer");
        assert!(pass.values.values().all(|v| v.is_finite()), "{id}: uniform values");
        assert!(keys.insert(pass.key.clone()), "{id}: duplicate pipeline cache key");
        assert_eq!(pkg.probes.len(), 5, "{id}: expected five pinned probes");
        for probe in &pkg.probes {
            assert!(pkg.probe_pass(probe).is_some(), "{id}: unusable probe binding");
        }
    }
    println!("Verified {} motion primitives, passes, exact controls and {} probe bindings", EXPECTED.len(), EXPECTED.len()*5);
}
