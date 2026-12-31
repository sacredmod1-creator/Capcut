#!/usr/bin/env python3
"""Build EmoCut's original, deterministic visual catalogue from installed manifests.
Requires Python 3.11+, pillow, numpy, wgpu==0.30.0 and a WebGPU adapter (Vulkan CPU is fine).
All picture packages run their actual WGSL under the host's linear/display contract.
No customer clips, external image downloads, or proprietary covers.
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
import argparse, copy, hashlib, math, re, struct, tomllib, json, random
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
import wgpu
from wgpu.utils import get_default_device
import photo_cover_source
ROOT=Path(__file__).resolve().parents[1]
PACKAGES=Path("src/crates/concat-effects/packages")
ANDROID=Path("src/crates/capcraft-android/android/app/src/main")
DEST=ANDROID/"assets/effect_covers"
SIZE=112; PAGE_COLS=8; PAGE_ROWS=8

def source(n=0, text=False, screen=None):
    """Original editorial illustration: city dusk and a vividly lit silhouetted figure.
    Use complementary color/geometry on incoming cut; no stock footage.
    """
    N=SIZE*2; rng=random.Random(43+n)
    x,y=np.meshgrid(np.linspace(0,1,N),np.linspace(0,1,N))
    a=np.array((16,25,53) if n%2==0 else (51,15,56)); b=np.array((60,112,163) if n%2==0 else (232,99,80))
    f=np.clip(.2+x*.42+y*.34,0,1)
    glow=np.exp(-((x-(.74 if n%2==0 else .28))**2+(y-.3)**2)/.055)
    rgb=a[None,None,:]*(1-f[:,:,None])+b[None,None,:]*f[:,:,None]+glow[:,:,None]*np.array([60,36,25])
    im=Image.fromarray(np.uint8(np.clip(rgb,0,255))).convert("RGBA");d=ImageDraw.Draw(im)
    if screen:
        d.rectangle((0,0,N,N),fill=screen)
    else:
        cx=int(N*(.72 if n%2==0 else .28));cy=int(N*.31);r=int(N*.21)
        sun=(255,215,139,255) if n%2==0 else (255,181,160,255)
        d.ellipse((cx-r,cy-r,cx+r,cy+r),fill=sun)
        for _ in range(16):
            px=rng.randrange(N); py=rng.randrange(5,N//2); rad=rng.choice([1,2])
            d.ellipse((px-rad,py-rad,px+rad,py+rad),fill=(210,229,247,255))
        for i in range(16):
            xx=i*N//16; hh=rng.randrange(21,72); top=int(N*.72)-hh
            col=(24+i%3*9,42+i%2*10,67+i%3*8,255) if n%2==0 else (56+i%2*10,24,55+i%4*8,255)
            d.rectangle((xx,top,xx+N//16-1,N*.76),fill=col)
            for wy in range(top+8,int(N*.72),9):
                if i%3!=0:d.rectangle((xx+4,wy,xx+7,wy+2),fill=(238,164,101,255))
        d.polygon([(0,N*.76),(N*.4,N*.71),(N,N*.77),(N,N),(0,N)],fill=(18,23,38,255))
        for i in range(8):
            y0=int(N*(.77+.03*i));d.line((0,y0,N,y0),fill=(34+i*2,50+i*2,80+i*2,255),width=1)
        d.line((0,N*.94,N*.5,N*.75,N,N*.95),fill=(119,166,186,255),width=2)
    # deliberately readable stylized subject, hair, rim light, coat.
    cx=N*.45 if n%2==0 else N*.57
    def pt(arr): return [(int(cx+N*x0),int(N*y0)) for x0,y0 in arr]
    d.polygon(pt([(-.10,.54),(-.22,.63),(-.28,.99),(.24,.99),(.21,.68),(.12,.54)]),fill=(21,28,54,255))
    d.polygon(pt([(-.04,.57),(-.12,.69),(-.08,.92),(.08,.92),(.12,.68),(.04,.57)]),fill=(107,184,190,255) if n%2==0 else (230,121,104,255))
    d.polygon(pt([(-.055,.47),(.065,.47),(.09,.61),(-.04,.64),(-.075,.56)]),fill=(201,126,105,255))
    d.ellipse((cx-N*.145,N*.20,cx+N*.145,N*.51),fill=(20,21,40,255))
    d.ellipse((cx-N*.105,N*.28,cx+N*.11,N*.51),fill=(243,174,133,255))
    d.polygon(pt([(-.14,.34),(-.12,.22),(.03,.18),(.15,.27),(.10,.40),(.065,.31),(-.005,.37),(-.035,.29),(-.10,.40)]),fill=(29,25,44,255))
    d.line(pt([(-.122,.24),(.01,.195),(.12,.26)]),fill=(243,183,116,255),width=3)
    d.line(pt([(-.075,.411),(-.035,.411)]),fill=(52,36,42,255),width=2)
    d.line(pt([(.035,.410),(.075,.404)]),fill=(52,36,42,255),width=2)
    d.line(pt([(-.015,.475),(.033,.475)]),fill=(150,79,78,255),width=2)
    d.line(pt([(-.10,.55),(-.20,.64),(-.25,.93)]),fill=(108,165,213,255),width=3)
    d.line(pt([(.10,.55),(.21,.68),(.23,.99)]),fill=(252,173,102,255),width=3)
    d.ellipse((cx+N*.09,N*.445,cx+N*.115,N*.47),fill=(255,224,137,255))
    if text:
        im=Image.new("RGBA",(N,N));d=ImageDraw.Draw(im)
        font=ImageFont.truetype("DejaVuSans-Bold.ttf",N//5)
        d.text((N*.11,N*.36),"EMO",font=font,fill=(255,220,163,255))
        d.text((N*.18,N*.56),"CUT",font=font,fill=(138,219,235,255))
    return im.resize((SIZE,SIZE),Image.Resampling.LANCZOS)

def linear(im):
    rgba=np.asarray(im.convert("RGBA"),dtype=np.float32)/255
    c=rgba[:,:,:3];rgba[:,:,:3]=np.where(c<=.04045,c/12.92,((c+.055)/1.055)**2.4)
    return rgba.astype(np.float16)

def display(rgba):
    c=np.clip(rgba[:,:,:3].astype(np.float32),0,1)
    c=np.where(c<=.0031308,c*12.92,1.055*c**(1/2.4)-.055)
    alpha=np.clip(rgba[:,:,3:4].astype(np.float32),0,1)
    bg=np.array([.09,.07,.14],np.float32)
    return Image.fromarray(np.rint((c*alpha+bg*(1-alpha))*255).astype(np.uint8),"RGB")

def packed_params(body,cfg):
    # Standard WGSL host layout for this catalogue's scalar, vector and vec4 curve fields.
    match=re.search(r'struct\s+Params\s*\{([^}]*)\}',body,re.S)
    defaults={p["key"]:p for p in cfg.get("param",[])}
    overrides=cfg.get("card",{}).get("params",{})
    # Curve card params may carry point coordinates; identity unless specified.
    data=bytearray(4096); off=0
    if match:
        fields=re.findall(r'(\w+)\s*:\s*(array\s*<\s*vec4\s*<\s*f32\s*>\s*,\s*\d+\s*>|vec[234]\s*<\s*f32\s*>|f32)',re.sub(r'//[^\n]*','',match.group(1)))
        for key,typ in fields:
            typ=re.sub(r'\s','',typ);p=defaults.get(key,{})
            v=overrides.get(key,p.get("default",0))
            if typ.startswith("array"):
                count=int(re.search(r',([0-9]+)>',typ)[1]);off=(off+15)//16*16
                pairs=[(0,0),(1,1)]
                for i,(xx,yy) in enumerate(pairs):struct.pack_into("<4f",data,off+i*16,xx,yy,1,2)
                off+=count*16
            elif typ.startswith("vec"):
                k=int(typ[3]);align=8 if k==2 else 16;off=(off+align-1)//align*align
                if k==4 and p.get("type")=="color":
                    val=[((int(v)>>shift)&255)/255 for shift in (24,16,8,0)]
                elif k==3:val=[overrides.get(key+".x",0),overrides.get(key+".y",0),overrides.get(key+".m",v)]
                else:val=[overrides.get(key+".x",.5),overrides.get(key+".y",.5)]+[0]*(k-2)
                struct.pack_into("<"+"f"*k,data,off,*val);off+=4*k
            else:
                struct.pack_into("<f",data,off,float(v));off+=4
    return bytes(data[:max(16,(off+15)//16*16)])

class Render:
    def __init__(self,root):
        self.dev=get_default_device();self.q=self.dev.queue;self.fmt="rgba16float"
        print("WebGPU adapter:",self.dev.adapter.info,flush=True)
        h=(root/"src/crates/concat-effects/src/shader.rs").read_text()
        self.constants=dict(re.findall(r'const (\w+): &str = r#"(.*?)"#;',h,re.S))
        self.sampler=self.dev.create_sampler(mag_filter="linear",min_filter="linear",address_mode_u="clamp-to-edge",address_mode_v="clamp-to-edge",address_mode_w="clamp-to-edge")
        self.lut=self.dev.create_texture(size=(2,2,2),dimension="3d",format=self.fmt,usage=wgpu.TextureUsage.TEXTURE_BINDING|wgpu.TextureUsage.COPY_DST)
        ident=np.array([[[[x,y,z,1] for x in range(2)] for y in range(2)] for z in range(2)],dtype=np.float16)
        self.q.write_texture({"texture":self.lut},ident.tobytes(),{"bytes_per_row":16,"rows_per_image":2},(2,2,2))
        self.reveal=self.texture(np.zeros((SIZE,SIZE,4),np.float16))
    def texture(self,a):
        h,w,_=a.shape
        t=self.dev.create_texture(size=(w,h,1),format=self.fmt,usage=wgpu.TextureUsage.TEXTURE_BINDING|wgpu.TextureUsage.COPY_DST)
        self.q.write_texture({"texture":t},a.tobytes(),{"bytes_per_row":w*8,"rows_per_image":h},(w,h,1));return t
    def render(self,path,cfg,im,other,times):
        d=self.dev;kind=cfg["effect"]["kind"];trans=kind=="transition"
        w=cfg.get("wgsl",{});entry=(cfg["transition"] if trans else w)["entry"];body=(path/entry).read_text()
        passes=w.get("pass",[]);space=w.get("space","linear").upper();c=self.constants
        pieces=(["TRANSITION_HEAD","TRANSITION_SAMPLE_LINEAR","BASICS","FORMAT2_BASICS","LINEAR_LIBRARY","VERTEX","TRANSITION_FRAGMENT_LINEAR"] if trans else
            ["EFFECT_HEAD","EFFECT_SAMPLE_"+space,"EFFECT_SAMPLE_PREMULTIPLIED","BASICS","FORMAT2_BASICS","DISPLAY_LIBRARY" if space=="DISPLAY" else "LINEAR_LIBRARY","VERTEX","EFFECT_FRAGMENT_"+space])
        host="\n".join(c[p] for p in pieces)
        for i,p in enumerate(passes):
            no=p["target"];host+=f"""
@group(0) @binding({2+i}) var {no}_picture: texture_2d<f32>;
fn {no}_at(uv:vec2<f32>)->vec4<f32>{{return textureSampleLevel({no}_picture,source_sampler,uv,0.0);}}
fn {no}_texel()->vec2<f32>{{return vec2<f32>(1.0)/vec2<f32>(textureDimensions({no}_picture));}}
@fragment fn fs_{no}(in:VsOut)->@location(0) vec4<f32>{{return {no}(in.uv);}}
"""
        module=d.create_shader_module(code=("struct Params { _unused: f32 }\n" if not re.search(r'struct\s+Params\b',body) else "")+body+"\n"+host)
        def texentry(i,dim="2d"):return {"binding":i,"visibility":wgpu.ShaderStage.FRAGMENT,"texture":{"sample_type":"float","view_dimension":dim,"multisampled":False}}
        def sampentry(i):return {"binding":i,"visibility":wgpu.ShaderStage.FRAGMENT,"sampler":{"type":"filtering"}}
        l0=d.create_bind_group_layout(entries=[texentry(0),sampentry(1)]+([texentry(2),sampentry(3)] if trans else [texentry(2+i) for i in range(len(passes))]))
        l1=d.create_bind_group_layout(entries=[{"binding":i,"visibility":wgpu.ShaderStage.FRAGMENT,"buffer":{"type":"uniform"}} for i in (0,1)])
        l2=d.create_bind_group_layout(entries=[texentry(0,"3d"),sampentry(1)])
        l3=d.create_bind_group_layout(entries=[texentry(0),sampentry(1)]) if not trans else None
        layout=d.create_pipeline_layout(bind_group_layouts=[l0,l1,l2]+([l3] if not trans else []))
        def pipe(entry):return d.create_render_pipeline(layout=layout,vertex={"module":module,"entry_point":"vs_main"},fragment={"module":module,"entry_point":entry,"targets":[{"format":self.fmt}]},primitive={"topology":"triangle-list"})
        pipes=[pipe("fs_"+p["target"]) for p in passes]+[pipe("fs_main")]
        a=self.texture(linear(im));b=self.texture(linear(other));pb=d.create_buffer_with_data(data=packed_params(body,cfg),usage=wgpu.BufferUsage.UNIFORM)
        lut=d.create_bind_group(layout=l2,entries=[{"binding":0,"resource":self.lut.create_view(dimension="3d")},{"binding":1,"resource":self.sampler}])
        # Text packages receive ordered words; all other source pixels use identity.
        rev=self.reveal
        if cfg["effect"].get("category")=="Text":
            rr=np.zeros((SIZE,SIZE,4),np.float16);rr[SIZE//2:,:,0]=1;rev=self.texture(rr)
        reveal=d.create_bind_group(layout=l3,entries=[{"binding":0,"resource":rev.create_view()},{"binding":1,"resource":self.sampler}]) if l3 else None
        frames=[]
        for t in times:
            frame=struct.pack("<4f",SIZE,SIZE,0,t) if trans else struct.pack("<8f",SIZE,SIZE,t,1.,t,4.,0,0)
            fb=d.create_buffer_with_data(data=frame,usage=wgpu.BufferUsage.UNIFORM)
            bind1=d.create_bind_group(layout=l1,entries=[{"binding":0,"resource":{"buffer":fb}},{"binding":1,"resource":{"buffer":pb}}])
            pictures=[a]*len(passes)
            for i,pipeline in enumerate(pipes):
                if trans:entries=[{"binding":0,"resource":a.create_view()},{"binding":1,"resource":self.sampler},{"binding":2,"resource":b.create_view()},{"binding":3,"resource":self.sampler}]
                else: entries=[{"binding":0,"resource":a.create_view()},{"binding":1,"resource":self.sampler}]+[{"binding":2+j,"resource":pic.create_view()} for j,pic in enumerate(pictures)]
                bind0=d.create_bind_group(layout=l0,entries=entries)
                target=d.create_texture(size=(SIZE,SIZE,1),format=self.fmt,usage=wgpu.TextureUsage.RENDER_ATTACHMENT|wgpu.TextureUsage.COPY_SRC|wgpu.TextureUsage.TEXTURE_BINDING)
                enc=d.create_command_encoder();r=enc.begin_render_pass(color_attachments=[{"view":target.create_view(),"resolve_target":None,"load_op":"clear","store_op":"store","clear_value":(0,0,0,0)}])
                r.set_pipeline(pipeline);r.set_bind_group(0,bind0);r.set_bind_group(1,bind1);r.set_bind_group(2,lut)
                if reveal:r.set_bind_group(3,reveal)
                r.draw(3);r.end();self.q.submit([enc.finish()])
                if i<len(pictures):pictures[i]=target
            raw=self.q.read_texture({"texture":target},{"bytes_per_row":SIZE*8,"rows_per_image":SIZE},(SIZE,SIZE,1))
            a16=np.frombuffer(raw,dtype=np.float16).reshape(SIZE,SIZE,4)
            if not np.isfinite(a16).all():raise ValueError("nonfinite shader preview")
            frames.append(display(a16))
        return frames

def illustration(id,name,kind):
    # Original semantic audio/body artwork. These are icons, NOT audio waveforms sampled from a recording or body model output.
    seed=int.from_bytes(hashlib.sha256(id.encode()).digest()[:4],"little");rng=random.Random(seed);N=SIZE*2
    hue=(seed%100)/100
    a=np.array([24,20,46]);b=np.array([58+int(80*hue),37+int(45*(1-hue)),104+int(80*hue)])
    xx,yy=np.meshgrid(np.linspace(-1,1,N),np.linspace(-1,1,N));f=np.clip(1-np.sqrt(xx*xx+yy*yy)*.65,0,1)
    im=Image.fromarray(np.uint8(a+f[:,:,None]*(b-a))).convert("RGB");d=ImageDraw.Draw(im)
    color=(90,238,218) if seed%3==0 else (235,149,239) if seed%3==1 else (255,207,137)
    if kind=="audio":
        for rad in (32,49,67,85):d.ellipse((N/2-rad,N/2-rad,N/2+rad,N/2+rad),outline=(77,74,127),width=2)
        # Words pick a graphic family; per-id seeded rhythm makes cards distinct.
        low=name.lower()
        wave="robot" in low or "digital" in low or "8-bit" in low
        echo=any(w in low for w in ("echo","reverb","hall","room","delay"))
        for j in range(25):
            x=20+j*7.6;amp=(.22+.78*math.sin(math.pi*j/24)**.8)*(rng.uniform(.3,1))
            if wave:amp=round(amp*5)/5
            h=int(7+amp*64);d.rounded_rectangle((x,N/2-h,x+4,N/2+h),radius=2,fill=color)
        if echo:
            for r in (91,102):d.arc((N/2-r,N/2-r,N/2+r,N/2+r),-60,90,fill=color,width=3)
        if any(w in low for w in ("deep","bass","low","monster")):d.line((30,N*.80,N-30,N*.80),fill=color,width=7)
        if any(w in low for w in ("high","child","girl","chip")):d.polygon([(N*.72,N*.26),(N*.83,N*.12),(N*.9,N*.26)],fill=color)
    else:
        im=source(seed%2).convert("RGB").resize((N,N),Image.Resampling.BICUBIC)
        d=ImageDraw.Draw(im); cx=N*.45 if seed%2==0 else N*.57
        label=name.lower()
        if "blur" in label or "focus" in label or "dream" in label:
            base=im.filter(ImageFilter.GaussianBlur(8));mask=Image.new("L",(N,N));ImageDraw.Draw(mask).ellipse((cx-N*.18,N*.14,cx+N*.18,N*.83),fill=255);im=Image.composite(im,base,mask.filter(ImageFilter.GaussianBlur(5)));d=ImageDraw.Draw(im)
        if "spot" in label:
            im=Image.blend(im,Image.new("RGB",(N,N),(4,2,14)),.48); d=ImageDraw.Draw(im);d.ellipse((cx-43,40,cx+43,165),outline=color,width=5)
        for k in range(2 if "prism" in label or "glitch" in label else 1):
            r=13+k*7;d.arc((cx-N*.18-r,N*.14-r,cx+N*.18+r,N*.68+r),50,310,fill=color,width=4)
        for _ in range(12 if "ember" in label or "aurora" in label else 5):
            px=rng.randrange(N);py=rng.randrange(N);d.ellipse((px,py,px+4,py+4),fill=color)
    return im.convert("RGB").resize((SIZE,SIZE),Image.Resampling.LANCZOS)

def score(im,base,other=None):
    a=np.asarray(im,dtype=float);b=np.asarray(base.convert("RGB"),dtype=float)
    delta=np.abs(a-b).mean()
    if other is not None:delta=min(delta,np.abs(a-np.asarray(other.convert("RGB"),dtype=float)).mean())
    # Avoid selecting washed-out flash frames which hide the visual mechanism.
    return delta*(.25+min(1,a.std()/42)) if a.std()>4 else 0

def main():
    ap=argparse.ArgumentParser();ap.add_argument("--root",type=Path,default=ROOT);ap.add_argument("--preview",type=Path,default=None);ap.add_argument("--cache",type=Path,default=None);ap.add_argument("--strict",action="store_true",help="fail if any installed picture shader cannot be rendered");args=ap.parse_args()
    root=args.root;out=root/DEST;out.mkdir(parents=True,exist_ok=True)
    renderer=Render(root);rendered=[];metrics=[]
    if args.cache:args.cache.mkdir(parents=True,exist_ok=True)
    signature=hashlib.sha256(Path(__file__).read_bytes()+(root/"src/crates/concat-effects/src/shader.rs").read_bytes()).digest()
    for mf in sorted((root/PACKAGES).glob("*/effect.toml")):
        cfg=tomllib.loads(mf.read_text());e=cfg["effect"];id=e["id"];kind=e["kind"];name=e["name"];mode="shader";error=None
        fixture=(Path(photo_cover_source.__file__).read_bytes()+(root/photo_cover_source.PHOTO).read_bytes()) if photo_cover_source.selected(root,id) else b""
        key=hashlib.sha256(signature+fixture+mf.read_bytes()+b"".join(f.read_bytes() for f in sorted(mf.parent.glob("*.wgsl")))).hexdigest()
        cached=args.cache/key if args.cache else None
        if cached is not None and cached.with_suffix(".png").exists() and cached.with_suffix(".json").exists():
            im=Image.open(cached.with_suffix(".png")).convert("RGB");metric=json.loads(cached.with_suffix(".json").read_text())
            rendered.append((id,name,kind,im));metrics.append(metric);continue
        if kind=="audio":im=illustration(id,name,kind);mode="audio-illustration"
        else:
            card=cfg.get("card",{})
            if photo_cover_source.selected(root,id):base=photo_cover_source.photo(root,SIZE,0);other=photo_cover_source.photo(root,SIZE,1)
            else:base=source(0,e.get("category")=="Text",card.get("screen"));other=source(1)
            times=[card["progress"]] if kind=="transition" and "progress" in card else [card["moment"]] if kind!="transition" and "moment" in card else [.32,.50,.68] if kind=="transition" else [.08,.27,.61,1.2,3.45,3.72,3.92]
            try:
                frames=renderer.render(mf.parent,cfg,base,other,times)
                im=max(frames,key=lambda f:score(f,base,other if kind=="transition" else None));delta=score(im,base,other if kind=="transition" else None)
                if delta<1.5 and not card.get("params"):
                    # Neutral default: test a representative in-range knob value.
                    knobs=[p for p in cfg.get("param",[]) if p.get("type") not in ("curve","wheel","color","point","bool") and isinstance(p.get("min"),(int,float)) and isinstance(p.get("max"),(int,float)) and isinstance(p.get("default"),(int,float))]
                    knobs.sort(key=lambda p:(p["key"] not in ("amount","intensity","strength","radius","angle","size"),p["key"]=="bpm"))
                    if knobs:
                        p=knobs[0];lo,hi,v=p["min"],p["max"],p["default"]
                        edge=hi if hi-v>=v-lo else lo;value=v+(.85*(edge-v))
                        if p.get("type")=="int":value=round(value)
                        trial=copy.deepcopy(cfg);trial.setdefault("card",{}).setdefault("params",{})[p["key"]]=value
                        variants=renderer.render(mf.parent,trial,base,other,times)
                        cand=max(variants,key=lambda f:score(f,base,other if kind=="transition" else None))
                        strength=score(cand,base,other if kind=="transition" else None)
                        if strength>delta:im,delta=cand,strength
            except Exception as exc:
                error=str(exc);mode="fallback-illustration";im=illustration(id,name,kind);delta=0
                print("FALLBACK",id,error.splitlines()[0],flush=True)
        rendered.append((id,name,kind,im));metric={"id":id,"name":name,"kind":kind,"mode":mode,**({"visual_delta":round(delta,3)} if kind!="audio" else {}),**({"error":error[:500]} if error else {})};metrics.append(metric)
        if cached is not None:
            im.save(cached.with_suffix(".png"));cached.with_suffix(".json").write_text(json.dumps(metric))
        if len(rendered)%20==0:print("Rendered",len(rendered),flush=True)
    body=(root/ANDROID/"java/io/github/artcraftandroid/capcraft/ui/editor/panels/BodyEffects.kt").read_text()
    for key,name in re.findall(r'BodyLook\("([^"]+)","?\s*"([^"]+)"\)',body):
        id="body."+key;rendered.append((id,name,"body",illustration(id,name,"body")));metrics.append({"id":id,"name":name,"kind":"body","mode":"body-illustration"})
    # Stable catalogue order, one bounded atlas page per 64 cards; no thousands of assets.
    rendered.sort(key=lambda r:r[0]);count=len(rendered);index={};pages=[];N=PAGE_COLS*PAGE_ROWS
    for page,at in enumerate(range(0,count,N)):
        atlas=Image.new("RGB",(PAGE_COLS*SIZE,PAGE_ROWS*SIZE),(18,15,25));filename=f"atlas_{page:02d}.webp"
        for k,(id,name,kind,im) in enumerate(rendered[at:at+N]):
            x=(k%PAGE_COLS)*SIZE;y=(k//PAGE_COLS)*SIZE;atlas.paste(im,(x,y));index[id]={"page":filename,"x":x,"y":y,"size":SIZE}
        atlas.save(out/filename,"WEBP",quality=84,method=6);pages.append(filename)
    for stale in out.glob("atlas_*.webp"):
        if stale.name not in pages:stale.unlink()
    (out/"index.json").write_text(json.dumps({"version":1,"tile_size":SIZE,"cards":index},sort_keys=True,separators=(",",":"))+"\n")
    if args.preview:
        args.preview.mkdir(parents=True,exist_ok=True)
        (args.preview/"report.json").write_text(json.dumps(metrics,indent=2))
        for kind in sorted(set(m["kind"] for m in metrics)):
            rows=[r for r in rendered if r[2]==kind];cols=7;cell=128;step=144
            sheet=Image.new("RGB",(cols*cell,math.ceil(len(rows)/cols)*step),(15,13,23));d=ImageDraw.Draw(sheet);font=ImageFont.truetype("DejaVuSans.ttf",10)
            for i,(id,name,kind,im) in enumerate(rows):
                x=i%cols*cell;y=i//cols*step;sheet.paste(im,(x+8,y+4))
                d.text((x+8,y+118),name[:20],font=font,fill=(236,228,247))
            sheet.save(args.preview/(kind+".jpg"),quality=92)
    modes={v:sum(m["mode"]==v for m in metrics) for v in sorted(set(m["mode"] for m in metrics))}
    print("Covers:",count,"mode:",modes,"pages:",len(pages),"bytes:",sum((out/f).stat().st_size for f in pages),flush=True)
    if args.strict and modes.get("fallback-illustration",0):raise SystemExit("Some shader cards failed")
if __name__=="__main__":main()
