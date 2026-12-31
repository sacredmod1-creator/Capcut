#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Ensure every visible body look has a native implementation and valid GPU links."""
from pathlib import Path
import json
import re
import tomllib

root = Path(__file__).resolve().parents[2]
native = root / "src/crates/capcraft-android/src/body.rs"
ui = root / "src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor/panels/BodyEffects.kt"
source = native.read_text()
source = source[source.index("fn looks("):source.index("/// A command from")]
catalog = {}
for file in (root / "src/crates/concat-effects/packages").glob("*/effect.toml"):
    manifest = tomllib.loads(file.read_text())
    catalog[manifest["effect"]["id"]] = manifest
looks = set(re.findall(r'"([a-z]+)" => \(', source))
visible = set(re.findall(r'BodyLook\("([a-z]+)",', ui.read_text()))
assert looks == visible, (looks-visible, visible-looks)
links = [json.loads(x) for x in re.findall(r'json!\((\{"id": "[^"]+", "params": \{[^}]*\}\})\)', source)]
assert len(links) >= len(looks)
for link in links:
    manifest = catalog[link["id"]]
    params = {x["key"]: x for x in manifest.get("param", [])}
    for key, value in link["params"].items():
        param = params[key]
        assert param["min"] <= value <= param["max"], (link, key)
print(f"PASS: {len(looks)} native body looks and {len(links)} effect links validated")
