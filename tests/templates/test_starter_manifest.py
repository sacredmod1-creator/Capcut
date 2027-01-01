#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Validate bundled starter effect parameters against actual installed TOML packages."""
import json
import os
import pathlib
import re
import tomllib
import unittest
ROOT=pathlib.Path(__file__).resolve().parents[2]
BASE=pathlib.Path(os.environ.get('STUDIO_NATIVE_BASE',str(ROOT)))
PACKAGES=BASE/'src/crates/concat-effects/packages'
FIXTURE=ROOT/'src/crates/concat-project/tests/fixtures/quick_create_commands.json'
HUB=ROOT/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/templates/SlotTemplateHub.kt'
EDITOR=BASE/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor/EditorViewModel.kt'
HOME=BASE/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/home/HomeScreen.kt'
class StarterTest(unittest.TestCase):
    def test_manifest_params(self):
        recipes=json.loads(FIXTURE.read_text()); count=0
        for entry in recipes:
            slots=entry['recipe']['slots']
            for i,slot in enumerate(slots):
                effects=[(e,{'effect','filter'}) for e in slot['effects']]
                if slot['transition'] is not None:
                    effects.append((slot['transition'],{'transition'}))
                    self.assertLessEqual(slot['transition']['duration_us'],min(slot['duration_us'],slots[i-1]['duration_us']))
                for e,kinds in effects:
                    manifest=tomllib.loads((PACKAGES/e['id']/'effect.toml').read_text())
                    self.assertEqual(manifest['effect']['id'],e['id'])
                    self.assertIn(manifest['effect']['kind'],kinds)
                    bounds={p['key']:p for p in manifest.get('param',[])}
                    for key,value in e['params'].items():
                        self.assertIn(key,bounds)
                        self.assertTrue(bounds[key]['min'] <= value/1e6 <= bounds[key]['max'],(e['id'],key,value))
                    count+=1
        self.assertGreaterEqual(count,24)
        print(f'PASS {count} native catalog bindings (effects/filters/transitions)')
    def test_offline_discovery_and_native_route(self):
        src=HUB.read_text()
        self.assertIn('var tab by remember{mutableStateOf(2)}',src)
        self.assertIn('LaunchedEffect(tab,server){if(tab==0',src)
        self.assertIn('StarterCard(starter){onUse(starter.recipe())}',src)
        self.assertIn('TIMELINE SCHEMATIC',src)
        self.assertIn('no included music',src)
        self.assertIn('Original clip audio is muted',src)
        self.assertIn('Community',src);self.assertIn('My templates',src)
        self.assertIn('onFill(picks.filterNotNull(),SlotTemplate.PREFIX+recipe.toString())',src)
        self.assertIn('CreatorTemplateHub(onUse = { templatePick = it }',HOME.read_text())
        editor=EDITOR.read_text()
        self.assertIn('SlotTemplate.decode(argument.removePrefix',editor)
        self.assertIn('SlotTemplate.commands(slots.getJSONObject(i),ids[i])',editor)
        self.assertIn('s.setCanvas(recipe.getInt("width")',editor)
        self.assertIn('s.applyBatch(batch.toString())',editor)
        self.assertIn('Template timing mismatch',editor)
        self.assertIn('s.save()',editor)
        items=re.findall(r'item\(span=\{GridItemSpan\(maxLineSpan\)\}\)\{\s*(?://[^\n]*\n\s*)?(\w+)',src)
        self.assertTrue(all(i=='Column' for i in items),items)
if __name__=='__main__':unittest.main()
