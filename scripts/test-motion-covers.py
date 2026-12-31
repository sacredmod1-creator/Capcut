#!/usr/bin/env python3
"""Offline packed motion atlas validation. Pillow + numpy, no GPU needed for this pass."""
from pathlib import Path
import argparse,json,re,tomllib,collections
from PIL import Image
import numpy as np
ROOT=Path(__file__).resolve().parents[1]
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--root',type=Path,default=ROOT);a=ap.parse_args()
    root=a.root
    assets=root/'src/crates/capcraft-android/android/app/src/main/assets/effect_motion'
    index=json.loads((assets/'index.json').read_text());assert index['version']==1
    manifests={}
    for p in (root/'src/crates/concat-effects/packages').glob('*/effect.toml'):
        effect=tomllib.loads(p.read_text())['effect'];manifests[effect['id']]=effect['kind']
    cards=index['cards'];pages=collections.defaultdict(list)
    assert set(m for m,k in manifests.items() if k=='transition')<=cards.keys(),'missing transition motion'
    for id,e in cards.items():
        assert manifests[id] in ('effect','transition')
        assert re.fullmatch(r'motion_\d{3}\.webp',e['page'])
        assert 48<=e['size']<=96 and 4<=e['frames']<=12 and 80<=e['delay_ms']<=250
        pages[e['page']].append((id,e))
    assert set(p.name for p in assets.glob('motion_*.webp'))==set(pages)
    for name,group in pages.items():
        file=assets/name;assert file.stat().st_size<=200000
        with Image.open(file) as image:
            for id,e in group:
                s=e['size'];y=e['y'];n=e['frames']
                assert image.width==s*n and 0<=y<=image.height-s and y%s==0
                frames=[np.asarray(image.crop((k*s,y,(k+1)*s,y+s)).convert('RGB'),dtype=np.int16) for k in range(n)]
                assert max(float(np.abs(f-frames[0]).mean()) for f in frames[1:])>=.18,id
            assert len({e['y'] for _,e in group})==len(group)
    print(f'PASS {len(cards)} motion cards, {sum(manifests[id]=="transition" for id in cards)} transitions, {len(pages)} bounded atlas pages, {sum((assets/name).stat().st_size for name in pages)} WebP bytes')
if __name__=='__main__':main()
