#!/usr/bin/env python3
"""Regression checks: new style shelf IDs reach their actual native cover and picker."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import json, re, tomllib, unittest
ROOT=Path(__file__).resolve().parents[2]
ANDROID=ROOT/'src/crates/capcraft-android/android/app/src/main'
PANELS=ANDROID/'java/io/github/artcraftandroid/capcraft/ui/editor/panels'
PACKAGES=ROOT/'src/crates/concat-effects/packages'
class LatestStyles(unittest.TestCase):
    def test_native_visible_covered(self):
        ids=re.findall(r'"([a-z][a-z0-9.\-]+)"',(PANELS/'LatestStyleIds.kt').read_text())
        self.assertEqual(len(ids),len(set(ids)))
        previous=json.loads((ROOT/"docs/studio-1.0.6-new-effect-ids.json").read_text())
        motion107=json.loads((ROOT/"docs/studio-1.0.7-new-effect-ids.json").read_text())
        latest=json.loads((ROOT/"docs/studio-1.0.8-new-effect-ids.json").read_text())+motion107
        self.assertEqual(ids[:len(latest)+len(previous)],latest+previous)
        self.assertEqual(len(previous),16)
        self.assertEqual(len(latest),24)
        self.assertFalse(set(latest)&set(previous))
        for i in latest+previous:
            manifest=tomllib.loads((PACKAGES/i/"effect.toml").read_text())
            self.assertEqual(manifest["effect"]["kind"],"effect")
            self.assertEqual(manifest["effect"]["intensity"],"amount")
            keys=[p["key"] for p in manifest["param"]]
            if i in previous:
                self.assertEqual(keys,["amount","speed","depth"])
            else:
                self.assertEqual(keys[:2],["amount","speed"])
                self.assertEqual(len(keys),4)
                self.assertEqual(len(set(keys)),4)
                for parameter in manifest["param"]:
                    self.assertLessEqual(parameter["min"],parameter["default"])
                    self.assertLessEqual(parameter["default"],parameter["max"])
            self.assertEqual(len(tomllib.loads((PACKAGES/i/"fixtures.toml").read_text())["probe"]),5)
        self.assertGreaterEqual(len(ids),30)
        packages={x['id']:x for x in (tomllib.loads(p.read_text())['effect'] for p in PACKAGES.glob('*/effect.toml'))}
        covers=json.loads((ANDROID/'assets/effect_covers/index.json').read_text())['cards']
        kinds=set()
        for i in ids:
            self.assertIn(i,packages)
            self.assertIn(i,covers)
            e=packages[i];kinds.add(e['kind'])
            if e['kind']=='effect':self.assertNotIn(e.get('category'),{'Cutout','Color','Basic','Text'})
            if e['kind']=='filter':self.assertNotEqual(e.get('category'),'Adjust')
        self.assertEqual(kinds,{'effect','filter','transition'})
        self.assertEqual(packages['capcraft.solar-trace']['category'],'Stylize')
        print(f'{len(ids)} new original styles registered with cover images')
    def test_picker_entry_points(self):
        for filename in ('Pickers.kt','PanelHost.kt'):
            code=(PANELS/filename).read_text()
            self.assertIn('LatestStyleIds.ids',code)
            self.assertIn('"New",',code)
            if filename == 'Pickers.kt':
                self.assertIn('remember(all) { VisualDiscovery.SearchIndex(', code)
                self.assertIn('searchIndex.find(query).mapNotNull { installed[it] }', code)
                self.assertIn('ChoiceGrid(shown.size + none, Modifier.weight(1f), key =', code)
                self.assertIn('No matching looks.', code)
                self.assertIn('My presets', code)
                self.assertIn('Recent', code)
                self.assertIn('VisualPresets.capture(p.presetSchema()', code)
                self.assertIn('VisualPresets.apply(chain, preset, schema', code)
                self.assertIn('this.apply(', code)
            else:
                self.assertIn('category.contains(query.trim()',code)
if __name__=='__main__':unittest.main()
