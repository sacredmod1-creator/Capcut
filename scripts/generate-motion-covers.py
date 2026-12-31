#!/usr/bin/env python3
"""Deterministic, offline motion cards sampled from real native shaders.
Reuses exact host contract in generate-effect-covers.py. No media downloads.
Run: python scripts/generate-motion-covers.py --strict --cache /tmp/motion-cache
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import argparse, copy, hashlib, importlib.util, json, math, tomllib
import numpy as np
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
S=72; N=10; ROWS=12; DELAY=105
SPEC=importlib.util.spec_from_file_location("stillcovers",Path(__file__).with_name("generate-effect-covers.py"))
G=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(G);G.SIZE=S
DEST=G.ANDROID/"assets/effect_motion"
def movement(frames):
    a=np.asarray(frames[0],dtype=np.int16)
    return max(float(np.abs(np.asarray(f,dtype=np.int16)-a).mean()) for f in frames[1:])
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--root',type=Path,default=ROOT);ap.add_argument('--cache',type=Path);ap.add_argument('--preview',type=Path);ap.add_argument('--strict',action='store_true');a=ap.parse_args()
    root=a.root;out=root/DEST;out.mkdir(exist_ok=True,parents=True)
    if a.cache:a.cache.mkdir(exist_ok=True,parents=True)
    if a.preview:a.preview.mkdir(exist_ok=True,parents=True)
    gpu=G.Render(root);moving=[];report=[]
    signature=hashlib.sha256(Path(__file__).read_bytes()+Path(G.__file__).read_bytes()+(root/'src/crates/concat-effects/src/shader.rs').read_bytes()).digest()
    for mf in sorted((root/G.PACKAGES).glob('*/effect.toml')):
        cfg=tomllib.loads(mf.read_text());e=cfg['effect'];kind=e['kind'];id=e['id']
        if kind not in ('effect','transition'):continue
        fixture=(Path(G.photo_cover_source.__file__).read_bytes()+(root/G.photo_cover_source.PHOTO).read_bytes()) if G.photo_cover_source.selected(root,id) else b""
        key=hashlib.sha256(signature+fixture+mf.read_bytes()+b''.join(f.read_bytes() for f in sorted(mf.parent.glob('*.wgsl')))).hexdigest()
        cache=a.cache/key if a.cache else None
        if cache and cache.with_suffix('.json').exists():
            m=json.loads(cache.with_suffix('.json').read_text())
            if m['mode']!='moving' or cache.with_suffix('.png').exists():
                report.append(m)
                if m['mode']=='moving':moving.append((id,e['name'],kind,Image.open(cache.with_suffix('.png')).convert('RGB')))
                continue
        try:
            card=cfg.get('card',{})
            if G.photo_cover_source.selected(root,id):base=G.photo_cover_source.photo(root,S,0);other=G.photo_cover_source.photo(root,S,1)
            else:base=G.source(0,e.get('category')=='Text',card.get('screen'));other=G.source(1)
            if kind=='transition':times=np.linspace(0,1,N).tolist()
            else:
                # One-second sequence for animated looping/intro effects.
                # Out effects begin near the clip tail in the real native host.
                shader=(mf.parent/cfg['wgsl']['entry']).read_text()
                ending=('fn outro(' in shader or 'frame.clip_length - frame.clip_time' in shader)
                # Out animations sample their actual end; intro and text sample
                # their native span rather than guessing from the package name.
                span=next((float(q['default']) for q in cfg.get('param',[]) if q['key']=='span'),1.0)
                end=3.999 if ending else min(3.999,max(.945,span+0.05))
                start=max(0,end-max(.945,span)) if ending else 0
                times=np.linspace(start,end,N).tolist()
            frames=gpu.render(mf.parent,cfg,base,other,times)
            d=movement(frames);demo={}
            # Sparse sparkles can vanish at 72px. Try actual in-range shader
            # controls once for an honest more visible demo, never fake motion.
            if d<.35 and kind=='effect' and d>0:
                trial=copy.deepcopy(cfg)
                for q in trial.get('param',[]):
                    if q['key'] in ('amount','size','density','strength') and isinstance(q.get('max'),(int,float)):
                        demo[q['key']]=q['max']
                if demo:
                    trial.setdefault('card',{}).setdefault('params',{}).update(demo)
                    variant=gpu.render(mf.parent,trial,base,other,times)
                    if movement(variant)>d:frames=variant;d=movement(variant)
                    else:demo={}
            mode='moving' if d>=0.35 else 'static' 
            # Distinct natural shader output, not arbitrary image pan/zoom.
            m={'id':id,'kind':kind,'name':e['name'],'mode':mode,'max_frame_change_8bit':round(d,4),'times':times,'demo_params':demo}
            if mode=='moving':
                strip=Image.new('RGB',(S*N,S))
                for i,f in enumerate(frames):strip.paste(f,(i*S,0))
                moving.append((id,e['name'],kind,strip))
                if cache:strip.save(cache.with_suffix('.png'))
        except Exception as exc:
            m={'id':id,'kind':kind,'name':e['name'],'mode':'failed','error':str(exc)[:600]}
            print('FAILED',id,str(exc).splitlines()[0],flush=True)
        report.append(m)
        if cache and m['mode']!='failed':cache.with_suffix('.json').write_text(json.dumps(m))
        if len(report)%20==0:print('Sampled',len(report),'moving',len(moving),flush=True)
    idx={};pages=[]
    for page,start in enumerate(range(0,len(moving),ROWS)):
        group=moving[start:start+ROWS];atlas=Image.new('RGB',(S*N,S*len(group)));name=f'motion_{page:03d}.webp'
        for i,(id,label,kind,strip) in enumerate(group):
            atlas.paste(strip,(0,i*S))
            idx[id]={'page':name,'y':i*S,'size':S,'frames':N,'delay_ms':DELAY}
        atlas.save(out/name,'WEBP',quality=76,method=4);pages.append(name)
        if (out/name).stat().st_size>200_000:raise ValueError(f'{name} exceeds page budget')
    for f in out.glob('motion_*.webp'):
        if f.name not in pages:f.unlink()
    (out/'index.json').write_text(json.dumps({'version':1,'cards':idx},sort_keys=True,separators=(',',':'))+'\n')
    # Validate the packaged assets after lossy compression: all moving cards
    # really contain different pixels; all geometry fits and the page stays small.
    for id,info in idx.items():
        with Image.open(out/info['page']) as img:
            assert img.width==N*S and info['y']+S<=img.height
            f=[img.crop((i*S,info['y'],(i+1)*S,info['y']+S)).convert('RGB') for i in range(N)]
            assert movement(f)>=0.18,(id,'compressed movement vanished')
    if a.preview:
        (a.preview/'report.json').write_text(json.dumps(report,indent=2))
        samples=sorted(moving,key=lambda r:r[0])
        # One visual example per group across the library in a ten-frame strip.
        sample_ids=['capcraft.beat-card-snap','capcraft.beat-split-glass','capcraft.beat-punch','capcraft.orbit-focus','capcraft.neon-orbit','capcraft.water-drop-reveal','capcraft.storm-bolt','capcraft.mosaic-reveal']
        selected=[r for r in samples if r[0] in sample_ids] or samples[:8]
        sheet=Image.new('RGB',(S*N,S*len(selected)+18*len(selected)),(15,13,23));d=ImageDraw.Draw(sheet)
        for j,(id,name,kind,strip) in enumerate(selected):
            y=j*(S+18);d.text((1,y+1),name,fill='white');sheet.paste(strip,(0,y+18))
        sheet.save(a.preview/'motion-frames.jpg',quality=90)
        if selected:
            _,_,_,strip=selected[0]
            frames=[strip.crop((i*S,0,(i+1)*S,S)).resize((216,216)) for i in range(N)]
            frames[0].save(a.preview/'actual-shader-motion.gif',save_all=True,append_images=frames[1:],duration=DELAY,loop=0)
    counts={k:sum(m['mode']==k for m in report) for k in ('moving','static','failed')}
    print('Motion covers:',counts,'pages',len(pages),'bytes',sum((out/f).stat().st_size for f in pages),flush=True)
    if a.strict and counts['failed']:raise SystemExit('Some shaders failed; no fake motion generated')
if __name__=='__main__':main()
