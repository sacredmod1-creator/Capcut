"""Validate the person-cutout preset wiring and package parameter specs."""
from pathlib import Path
import json,re,tomllib,unittest
ROOT=Path(__file__).resolve().parents[2]
NATIVE=ROOT/'src/crates/capcraft-android/src/body.rs'
UI=ROOT/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor/panels/BodyEffects.kt'
PKG=ROOT/'src/crates/concat-effects/packages'
class BodyReference(unittest.TestCase):
    def test_new_body_effects_share_mask_path(self):
        src=NATIVE.read_text();ui=UI.read_text()
        for kind in ['subjectgaussian','subjectmosaic','phantomsilhouette','backgroundswing']:
            self.assertIn(f'BodyLook("{kind}",',ui)
            block=re.search(r'"'+kind+r'" => \((.*?)\n        \),',src,re.S).group(1)
            objects=re.findall(r'json!\((\{[^\n]+\})\)',block)
            self.assertTrue(objects,kind)
            for raw in objects:
                d=json.loads(raw); cfg=tomllib.loads((PKG/d['id']/'effect.toml').read_text())
                ps={p['key']:p for p in cfg.get('param',[])}
                for key,v in d['params'].items():
                    self.assertIn(key,ps);self.assertLessEqual(ps[key]['min'],v);self.assertLessEqual(v,ps[key]['max'])
        self.assertIn('mode: CutoutMode::Auto',src)
        self.assertIn('self.find_masks(media, listener)',src)
        self.assertNotIn('BodyLook("facemosaic"',ui)
if __name__=='__main__':unittest.main()
