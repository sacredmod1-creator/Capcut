#!/usr/bin/env python3
"""Append Studio 1.0.8 portrait shader covers without recompressing previous pages.
Uses local licensed Andrea Musto Pexels 14506275 cutout, no external download.
Requires same native host renderer (wgpu, Pillow, NumPy) as existing covers.
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
import argparse, copy, hashlib, importlib.util, json, math, re, tomllib
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageOps,ImageFilter
ROOT=Path(__file__).resolve().parents[1]
SPEC=importlib.util.spec_from_file_location("cover_native",ROOT/"scripts/generate-effect-covers.py")
G=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(G)
PHOTO=G.ANDROID/"res/drawable-nodpi/home_hero_portrait.webp"
PHOTO_HASH="c67e0362a9cf83dbe896afba90947ddafad5261ca2759206f7fd50052e488347"
IDS=json.loads((ROOT/"docs/studio-1.0.8-new-effect-ids.json").read_text())
NFRAMES=10; MOTION_SIZE=72; MOTION_ROWS=12

from photo_cover_source import photo

def delta(a,b):
    return float(np.abs(np.asarray(a,dtype=np.int16)-np.asarray(b,dtype=np.int16)).mean())

def motion(frames):
    return max(delta(frames[0],f) for f in frames[1:])

def old_index(out,prefix):
    idx=json.loads((out/"index.json").read_text());cards=idx["cards"]
    old={i:c for i,c in cards.items() if i not in IDS}
    protected={c["page"] for c in old.values()}
    # Can rerun deterministically; never modify a page occupied by old cards.
    ours={c["page"] for i,c in cards.items() if i in IDS}
    assert not (protected & ours)
    for page in ours:
        (out/page).unlink(missing_ok=True)
    start=max((int(re.search(r'(\d+)\.webp$',p).group(1)) for p in protected),default=-1)+1
    hashes={p:hashlib.sha256((out/p).read_bytes()).hexdigest() for p in protected}
    return idx,old,start,hashes

def main():
    ap=argparse.ArgumentParser();ap.add_argument("--root",type=Path,default=ROOT);ap.add_argument("--preview",type=Path,required=True);a=ap.parse_args()
    a.preview.mkdir(parents=True,exist_ok=True)
    root=a.root
    still_out=root/G.DEST;motion_out=root/G.ANDROID/"assets/effect_motion"
    still_idx,cards,start,still_hash=old_index(still_out,"atlas")
    mot_idx,mcards,mstart,mot_hash=old_index(motion_out,"motion")
    still=[];moving=[];metrics=[]
    G.SIZE=112;render=G.Render(root);base=photo(root,112,0);other=photo(root,112,1)
    base.save(a.preview/"original-A.png");other.save(a.preview/"original-B.png")
    for eid in IDS:
        p=root/G.PACKAGES/eid;cfg=tomllib.loads((p/"effect.toml").read_text());e=cfg["effect"];kind=e["kind"]
        base=G.photo_cover_source.fixture(root,112,0,eid,e.get("category",""));other=G.photo_cover_source.fixture(root,112,1,eid,e.get("category",""))
        times=[.25,.42,.58,.75] if kind=="transition" else [0.] if kind=="filter" else [.17,.36,.62,.9,1.25,1.7]
        frames=render.render(p,cfg,base,other,times)
        scored=[G.score(f,base,other if kind=="transition" else None) for f in frames]
        i=int(np.argmax(scored));img=frames[i]
        # Use actual frame and actual adjustable parameters. No synthetic effects.
        assert delta(img,base.convert("RGB"))>.2,eid
        still.append((eid,e["name"],img))
        metrics.append({"id":eid,"kind":kind,"static_delta_8bit":round(delta(img,base.convert("RGB")),4),"static_time":times[i]})
        print("STATIC",eid,round(scored[i],3),flush=True)
    # All 32 fit in a fresh page. Earlier atlas pages and index coordinates stay byte-identical.
    for i in range(0,len(still),64):
        atlas=Image.new("RGB",(112*8,112*8),(18,15,25));name=f"atlas_{start+i//64:02d}.webp"
        assert not (still_out/name).exists()
        for j,(eid,label,img) in enumerate(still[i:i+64]):
            x=(j%8)*112;y=(j//8)*112;atlas.paste(img,(x,y));cards[eid]={"page":name,"x":x,"y":y,"size":112}
        atlas.save(still_out/name,"WEBP",quality=84,method=6)
    # Render 10 clips from exact native time progression against same portrait fixtures.
    G.SIZE=MOTION_SIZE;render=G.Render(root);base=photo(root,MOTION_SIZE,0);other=photo(root,MOTION_SIZE,1)
    for metric in metrics:
        eid=metric["id"]
        if metric["kind"]=="filter":continue
        p=root/G.PACKAGES/eid;cfg=tomllib.loads((p/"effect.toml").read_text())
        e=cfg["effect"];base=G.photo_cover_source.fixture(root,MOTION_SIZE,0,eid,e.get("category",""));other=G.photo_cover_source.fixture(root,MOTION_SIZE,1,eid,e.get("category",""))
        times=np.linspace(0,1,NFRAMES).tolist() if metric["kind"]=="transition" else np.linspace(0,.96,NFRAMES).tolist()
        frames=render.render(p,cfg,base,other,times);strength=motion(frames);demo={}
        if strength<.35:
            trial=copy.deepcopy(cfg)
            for q in trial.get("param",[]):
                if q["key"] in ("amount","depth"):demo[q["key"]]=q["max"]
            trial.setdefault("card",{}).setdefault("params",{}).update(demo)
            frames=render.render(p,trial,base,other,times);strength=motion(frames)
        assert strength>=.35,(eid,strength)
        metric["motion_delta_8bit"]=round(strength,4);metric["motion_times"]=times;metric["demo_params"]=demo
        strip=Image.new("RGB",(NFRAMES*MOTION_SIZE,MOTION_SIZE))
        for j,f in enumerate(frames):strip.paste(f,(j*MOTION_SIZE,0))
        moving.append((eid,cfg["effect"]["name"],strip))
        print("MOTION",eid,round(strength,3),flush=True)
    for i in range(0,len(moving),MOTION_ROWS):
        group=moving[i:i+MOTION_ROWS];name=f"motion_{mstart+i//MOTION_ROWS:03d}.webp"
        atlas=Image.new("RGB",(MOTION_SIZE*NFRAMES,MOTION_SIZE*len(group)))
        assert not (motion_out/name).exists()
        for j,(eid,label,strip) in enumerate(group):
            atlas.paste(strip,(0,j*MOTION_SIZE));mcards[eid]={"page":name,"y":j*MOTION_SIZE,"size":MOTION_SIZE,"frames":NFRAMES,"delay_ms":105}
        for quality in (76,72,68,64,60):
            atlas.save(motion_out/name,"WEBP",quality=quality,method=4)
            if (motion_out/name).stat().st_size<=200000:break
        assert (motion_out/name).stat().st_size<=200000,(name,(motion_out/name).stat().st_size)
        with Image.open(motion_out/name) as compressed:
            for j,(eid,_,_) in enumerate(group):
                f=[compressed.crop((k*MOTION_SIZE,j*MOTION_SIZE,(k+1)*MOTION_SIZE,(j+1)*MOTION_SIZE)).convert("RGB") for k in range(NFRAMES)]
                measured=motion(f);assert measured>=.18,(eid,measured)
                next(v for v in metrics if v["id"]==eid)["compressed_motion_delta_8bit"]=round(measured,4)
    for out,hashes in [(still_out,still_hash),(motion_out,mot_hash)]:
        for page,sha in hashes.items():assert hashlib.sha256((out/page).read_bytes()).hexdigest()==sha,page
    still_idx["cards"]=cards;mot_idx["cards"]=mcards
    for out,idx in [(still_out,still_idx),(motion_out,mot_idx)]:
        (out/"index.json").write_text(json.dumps(idx,sort_keys=True,separators=(",",":"))+"\n")
    report={"portrait_source_sha256":PHOTO_HASH,"old_static_pages_preserved":len(still_hash),"old_motion_pages_preserved":len(mot_hash),"static_count":len(cards),"motion_count":len(mcards),"new_styles":metrics}
    (a.preview/"report.json").write_text(json.dumps(report,indent=2)+"\n")
    # Contact sheet uses wide caption-safe cards rather than truncating long
    # effect names. Actual source and shader renders remain untouched.
    font=ImageFont.truetype("DejaVuSans.ttf",14)
    heading=ImageFont.truetype("DejaVuSans-Bold.ttf",20)
    cell=188;row=219;cols=4;top=58
    tiles=[("source-a","Original portrait A",Image.open(a.preview/"original-A.png")),("source-b","Original portrait B",Image.open(a.preview/"original-B.png"))]+still
    sheet=Image.new("RGB",(cols*cell,top+math.ceil(len(tiles)/cols)*row+24),(14,21,38));d=ImageDraw.Draw(sheet)
    d.text((12,9),"EmoCut reference expansion • 12 native effects",font=heading,fill=(241,244,252))
    d.text((12,34),"Actual shader renders • local licensed portrait fixture",font=font,fill=(166,189,215))
    for i,(_,label,img) in enumerate(tiles):
        x=(i%cols)*cell;y=top+(i//cols)*row
        sheet.paste(img.resize((168,168),Image.Resampling.LANCZOS),(x+10,y+8))
        words=label.split();lines=[];line=""
        for word in words:
            candidate=(line+" "+word).strip()
            if d.textlength(candidate,font=font)>cell-18 and line:
                lines.append(line);line=word
            else:line=candidate
        if line:lines.append(line)
        for j,line in enumerate(lines):
            d.text((x+10,y+183+j*16),line,font=font,fill=(241,244,252))
    sheet.save(a.preview/"portrait-effect-covers.jpg",quality=94)
    # Compact preview GIF directly from native generated strips, 12 moving effects sampled.
    showcase=moving;frames=[]
    for j in range(NFRAMES):
        img=Image.new("RGB",(4*112,3*99),(14,21,38));d=ImageDraw.Draw(img)
        for i,(_,label,strip) in enumerate(showcase):
            x=(i%4)*112;y=(i//4)*99
            tile=strip.crop((j*MOTION_SIZE,0,(j+1)*MOTION_SIZE,MOTION_SIZE)).resize((90,72))
            img.paste(tile,(x+11,y+3));d.text((x+3,y+79),label[:16],font=ImageFont.truetype("DejaVuSans.ttf",10),fill=(241,244,252))
        frames.append(img)
    frames[0].save(a.preview/"portrait-motion-demo.gif",save_all=True,append_images=frames[1:],duration=105,loop=0)
    print("PASS",len(cards),"static",len(mcards),"motion; preserved",len(still_hash),len(mot_hash),"old pages",flush=True)
if __name__=="__main__":main()
