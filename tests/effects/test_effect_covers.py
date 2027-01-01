#!/usr/bin/env python3
"""No extra pip dependency. Check every installed package and body ID has a bounded atlas rect."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import json, re, sys, unittest, tomllib
ROOT=Path(sys.argv.pop(1)).resolve() if len(sys.argv)>1 else Path(__file__).resolve().parents[2]
ANDROID=ROOT/"src/crates/capcraft-android/android/app/src/main"
COVERS=ANDROID/"assets/effect_covers"
PANELS=ANDROID/"java/io/github/artcraftandroid/capcraft/ui/editor/panels"
def dimensions(p):
    b=p.read_bytes()
    assert b[:4]==b"RIFF" and b[8:12]==b"WEBP"
    pos=12
    while pos+8<=len(b):
        tag=b[pos:pos+4];n=int.from_bytes(b[pos+4:pos+8],"little");v=b[pos+8:pos+8+n]
        if tag==b"VP8X":return int.from_bytes(v[4:7],"little")+1,int.from_bytes(v[7:10],"little")+1
        if tag==b"VP8 ":
            assert v[3:6]==b"\x9d\x01\x2a";return int.from_bytes(v[6:8],"little")&0x3fff,int.from_bytes(v[8:10],"little")&0x3fff
        if tag==b"VP8L":
            assert v[0]==0x2f;n=int.from_bytes(v[1:5],"little");return (n&0x3fff)+1,((n>>14)&0x3fff)+1
        pos+=8+n+(n%2)
    raise ValueError("No WebP dimension header")
class Covers(unittest.TestCase):
    def test_complete_installed_catalogue(self):
        ids={tomllib.loads(p.read_text())["effect"]["id"] for p in (ROOT/"src/crates/concat-effects/packages").glob("*/effect.toml")}
        ids|={"body."+m for m in re.findall(r'BodyLook\("([^"]+)"\s*,',(PANELS/"BodyEffects.kt").read_text())}
        cards=json.loads((COVERS/"index.json").read_text())["cards"]
        self.assertEqual(set(cards),ids);self.assertGreaterEqual(len(ids),300)
        print("Covered",len(ids),"installed IDs")
    def test_atlas_bounds_unique_and_compact(self):
        index=json.loads((COVERS/"index.json").read_text());size=index["tile_size"];cards=index["cards"]
        pages={p.name:dimensions(p) for p in COVERS.glob("atlas_*.webp")}
        # Each append-only release deliberately leaves the old compressed atlas
        # untouched. Require the exact compact number of pages per release.
        added106=set(json.loads((ROOT/"docs/studio-1.0.6-new-effect-ids.json").read_text()))
        added107=set(json.loads((ROOT/"docs/studio-1.0.7-new-effect-ids.json").read_text()))
        self.assertFalse(added106 & added107)
        added108=set(json.loads((ROOT/"docs/studio-1.0.8-new-effect-ids.json").read_text()))
        self.assertFalse(added108 & (added106|added107))
        groups=[set(cards)-added106-added107-added108,added106,added107,added108]
        used=set()
        for group in groups:
            own={cards[eid]["page"] for eid in group}
            self.assertFalse(own & used)
            self.assertEqual(len(own),(len(group)+63)//64)
            used |= own
        self.assertEqual(set(pages),used);self.assertLessEqual(len(pages),16);rects=set()
        for id,c in cards.items():
            self.assertIn(c["page"],pages);self.assertEqual(c["size"],size)
            w,h=pages[c["page"]];self.assertEqual((w,h),(size*8,size*8));x,y=c["x"],c["y"]
            self.assertTrue(0<=x<=w-size and 0<=y<=h-size and x%size==0 and y%size==0,id)
            key=(c["page"],x,y);self.assertNotIn(key,rects,id);rects.add(key)
        self.assertEqual(set(pages),{x["page"] for x in cards.values()})
        bytes_=sum((COVERS/p).stat().st_size for p in pages)
        self.assertLess(bytes_,2_000_000);print("Assets",len(pages),"pages,",bytes_,"bytes")
    def test_motion_atlas_catalogue(self):
        motion=ANDROID/"assets/effect_motion"
        cards=json.loads((motion/"index.json").read_text())["cards"]
        manifests={e["id"]:e["kind"] for e in (tomllib.loads(p.read_text())["effect"] for p in (ROOT/"src/crates/concat-effects/packages").glob("*/effect.toml"))}
        self.assertTrue({i for i,k in manifests.items() if k=="transition"} <= set(cards))
        added=set(json.loads((ROOT/"docs/studio-1.0.6-new-effect-ids.json").read_text())) | set(json.loads((ROOT/"docs/studio-1.0.7-new-effect-ids.json").read_text()))
        added |= set(json.loads((ROOT/"docs/studio-1.0.8-new-effect-ids.json").read_text()))
        self.assertTrue(added <= set(cards),"all new animated shaders need real motion previews")
        pages={p.name:dimensions(p) for p in motion.glob("motion_*.webp")}
        self.assertLessEqual(len(pages),36)
        bounds=set()
        for i,e in cards.items():
            self.assertIn(manifests[i],("effect","transition"))
            self.assertIn(e["page"],pages)
            w,h=pages[e["page"]];n=e["size"];y=e["y"]
            self.assertTrue(48<=n<=96 and 4<=e["frames"]<=12 and 80<=e["delay_ms"]<=250)
            self.assertTrue(w==n*e["frames"] and 0<=y<=h-n and y%n==0)
            key=(e["page"],y);self.assertNotIn(key,bounds);bounds.add(key)
        self.assertEqual(set(pages),{e["page"] for e in cards.values()})
        self.assertTrue(all((motion/p).stat().st_size<=200000 for p in pages))
        self.assertLessEqual(sum((motion/p).stat().st_size for p in pages),7_200_000)
        print("Motion atlas",len(cards),"cards",len(pages),"pages")
    def test_native_picker_integration(self):
        for filename in ("Pickers.kt","PanelHost.kt","AudioEffects.kt","BodyEffects.kt"):
            self.assertIn("EffectCover(",(PANELS/filename).read_text())
        code=(PANELS/"EffectCovers.kt").read_text()
        for expected in ("Dispatchers.IO","12 shl 20","6 shl 20","index.json","Bitmap.createBitmap"):
            self.assertIn(expected,code)
if __name__=="__main__":unittest.main()
