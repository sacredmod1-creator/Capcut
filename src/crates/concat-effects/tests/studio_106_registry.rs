// SPDX-License-Identifier: AGPL-3.0-or-later
//! Verify the new packages through the same embedded native catalogue and shader
//! pass construction path used by the Android compositor, not just TOML parsing.
use concat_effects::{Catalogue, Kind};
use concat_project::model::AppliedFilter;

const IDS: &[&str] = &[
    "capcraft.prism-gyroscope",
    "capcraft.echo-zoom-stack",
    "capcraft.glitch-packet-cascade",
    "capcraft.digital-bitplane-scan",
    "capcraft.magnetic-ribbon-twist",
    "capcraft.cinematic-prism-curtain",
    "capcraft.super16-splice",
    "capcraft.film-chemistry-bloom",
    "capcraft.lenticular-gold-flare",
    "capcraft.spectral-gobo-dance",
    "capcraft.ink-wash-tide",
    "capcraft.paper-collage-rip",
    "capcraft.holographic-mesh-fold",
    "capcraft.aurora-spectrum-fog",
    "capcraft.chrome-tunnel-sweep",
    "capcraft.fresnel-orbit-lens",
];

#[test]
fn new_native_packages_load_and_create_renderer_passes() {
    let catalogue = Catalogue::builtin();
    let mut keys = std::collections::BTreeSet::new();
    for id in IDS {
        let pkg = catalogue.get(id).unwrap_or_else(|| panic!("missing built-in {id}"));
        assert_eq!(pkg.id(), *id);
        assert_eq!(pkg.kind(), Kind::Effect);
        assert!(pkg.shader().is_some(), "{id}: missing GPU program");
        assert_eq!(pkg.manifest.params.iter().map(|p| p.key.as_str()).collect::<Vec<_>>(),
            vec!["amount", "speed", "depth"], "{id}: knobs");
        assert_eq!(pkg.probes.len(), 5, "{id}: expected five pinned native probes");
        let applied = AppliedFilter::new(*id);
        let passes = catalogue.shader_passes(&[applied], None);
        assert_eq!(passes.len(), 1, "{id}: not rendered");
        let pass = &passes[0];
        assert_eq!(pass.package.as_str(), *id);
        assert!(pass.source.contains("fn effect("), "{id}: shader entrypoint");
        assert!(pass.params.len() >= 16, "{id}: uniform buffer");
        assert!(pass.values.values().all(|v| v.is_finite()), "{id}: uniform values");
        assert!(keys.insert(pass.key.clone()), "{id}: duplicate pipeline cache key");
        for probe in &pkg.probes {
            assert!(pkg.probe_pass(probe).is_some(), "{id}: unusable probe pass");
        }
    }
    println!("Verified {} original native packages, renderer passes and {} probe bindings", IDS.len(), IDS.len()*5);
}
