"""Headless native WGSL package smoke tests and RGBA16F fixture probes.

Install wgpu==0.30.0 pillow numpy, then:
    python scripts/preview-emocut-effects-beta7.py --out /tmp/emocut-effects-preview
Use --write-fixtures only to intentionally update the checked-in pins.
This tests actual shader code on a host GPU adapter, not Android's full renderer.
"""
from pathlib import Path
import argparse, importlib.util, json, struct, tomllib
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import wgpu
from wgpu.utils import get_default_device

ROOT=Path(__file__).resolve().parent.parent
SPEC=importlib.util.spec_from_file_location("original_effect_preview",ROOT/"scripts/preview-added-effects.py")
HELP=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(HELP)
IDS=['beat-orbit-zoom', 'beat-shard-burst', 'beat-echo-outline', 'beat-gold-curtain', 'beat-mirror-crash', 'beat-tunnel-pulse', 'ribbon-wrap', 'cylinder-roll', 'cube-viewport', 'floating-diamond', 'folding-fan', 'receding-floor', 'photo-contact-sheet', 'halation-ring', 'streaking-star', 'hex-bokeh', 'light-vortex', 'polarized-glass', 'barrel-edge-bloom', 'mirror-tube', 'selective-hue-pop', 'color-neg-edge', 'pointillist', 'mosaic-stained-glass', 'crumpled-paper', 'engraved-lines', 'liquid-metal', 'crt-bend', 'raster-fold', 'chromatic-shear', 'signal-lock', 'night-vision-scope', 'shooting-stars', 'lightning-field', 'bubble-lens', 'petal-ribbon', 'rain-window-rivulets', 'floating-lotus', 'glowing-orbs', 'sunbeam-dust', 'moving-spark-curtain', 'volumetric-fog-bands']
W,H=320,480
STATIC={'color-neg-edge', 'engraved-lines', 'barrel-edge-bloom', 'streaking-star', 'pointillist', 'selective-hue-pop', 'mosaic-stained-glass', 'halation-ring'}

def pixel_diff(a,b):
    return float(np.abs(a.astype(np.float32)-b.astype(np.float32)).mean())

def render_factory(dev,shader,rgba,fmt):
    rows,cols=rgba.shape[:2]
    stride=8 if fmt=="rgba16float" else 4
    dtype=np.float16 if fmt=="rgba16float" else np.uint8
    tex=dev.create_texture(size=(cols,rows,1),format=fmt,usage=wgpu.TextureUsage.TEXTURE_BINDING|wgpu.TextureUsage.COPY_DST)
    dev.queue.write_texture({"texture":tex},rgba.astype(dtype).tobytes(),{"bytes_per_row":cols*stride,"rows_per_image":rows},(cols,rows,1))
    sampler=dev.create_sampler(mag_filter="linear",min_filter="linear",address_mode_u="clamp-to-edge",address_mode_v="clamp-to-edge")
    # Native engine uses an explicit layout, including frame uniform when an
    # individual static shader does not address it; mirror that ABI.
    l0=dev.create_bind_group_layout(entries=[
        {"binding":0,"visibility":wgpu.ShaderStage.FRAGMENT,"texture":{"sample_type":"float","view_dimension":"2d","multisampled":False}},
        {"binding":1,"visibility":wgpu.ShaderStage.FRAGMENT,"sampler":{"type":"filtering"}}])
    l1=dev.create_bind_group_layout(entries=[
        {"binding":0,"visibility":wgpu.ShaderStage.FRAGMENT,"buffer":{"type":"uniform"}},
        {"binding":1,"visibility":wgpu.ShaderStage.FRAGMENT,"buffer":{"type":"uniform"}}])
    layout=dev.create_pipeline_layout(bind_group_layouts=[l0,l1])
    pipe=dev.create_render_pipeline(layout=layout,vertex={"module":shader,"entry_point":"vs"},fragment={"module":shader,"entry_point":"fs","targets":[{"format":fmt}]},primitive={"topology":"triangle-list"})
    bg0=dev.create_bind_group(layout=pipe.get_bind_group_layout(0),entries=[{"binding":0,"resource":tex.create_view()},{"binding":1,"resource":sampler}])
    def render(t,values,clip_length=4.0):
        fb=dev.create_buffer_with_data(data=struct.pack("<8f",cols,rows,t,1,t,clip_length,0,0),usage=wgpu.BufferUsage.UNIFORM)
        vals=values+[0.0]*(4-len(values))
        pb=dev.create_buffer_with_data(data=struct.pack("<4f",*vals),usage=wgpu.BufferUsage.UNIFORM)
        bg=dev.create_bind_group(layout=pipe.get_bind_group_layout(1),entries=[{"binding":0,"resource":{"buffer":fb}},{"binding":1,"resource":{"buffer":pb}}])
        target=dev.create_texture(size=(cols,rows,1),format=fmt,usage=wgpu.TextureUsage.RENDER_ATTACHMENT|wgpu.TextureUsage.COPY_SRC)
        enc=dev.create_command_encoder();r=enc.begin_render_pass(color_attachments=[{"view":target.create_view(),"resolve_target":None,"load_op":"clear","store_op":"store","clear_value":(0,0,0,0)}])
        r.set_pipeline(pipe);r.set_bind_group(0,bg0);r.set_bind_group(1,bg);r.draw(3);r.end();dev.queue.submit([enc.finish()])
        raw=dev.queue.read_texture({"texture":target},{"bytes_per_row":cols*stride,"rows_per_image":rows},(cols,rows,1))
        return np.frombuffer(raw,dtype=dtype).reshape(rows,cols,4).copy()
    return render

def main():
    ap=argparse.ArgumentParser();ap.add_argument("--out",type=Path,default=Path("emocut-effect-beta7-preview-output"))
    ap.add_argument("--write-fixtures",action="store_true");args=ap.parse_args();args.out.mkdir(exist_ok=True,parents=True)
    dev=get_default_device();print("Adapter",dev.adapter.info,flush=True)
    rgba=HELP.source()
    img=Image.fromarray(rgba,"RGBA");d=ImageDraw.Draw(img)
    try:font=ImageFont.truetype("DejaVuSans-Bold.ttf",24)
    except OSError:font=ImageFont.load_default()
    d.rectangle((23,360,298,400),fill=(11,20,32,255));d.text((34,369),"EMOCUT",font=font,fill=(225,239,249,255))
    rgba=np.array(img)
    entries=[("ORIGINAL",img.convert("RGB"))];metrics=[]
    for eid in IDS:
        path=ROOT/"src/crates/concat-effects/packages"/("capcraft."+eid)
        cfg=tomllib.loads((path/"effect.toml").read_text());params=cfg["param"]
        keys=[p["key"] for p in params];assert keys[0]=="amount" and len(keys)<=4
        vals=[float(p["default"]) for p in params]
        shader=dev.create_shader_module(code=HELP.HEAD+(path/"effect.wgsl").read_text())
        render=render_factory(dev,shader,rgba,"rgba8unorm")
        zero=render(.23,[0.0]+vals[1:]);error=int(np.max(np.abs(zero.astype(np.int32)-rgba.astype(np.int32))))
        assert error<=1,(eid,"zero changed source",error)
        # Sample multiple times, avoiding choosing a frame before the animated effect.
        samples=[.08,.22,.54,.79,1.17]
        strong=[100.0]+vals[1:]
        frames=[render(t,strong) for t in samples]
        defaults=[render(t,vals) for t in samples]
        default_delta=max(pixel_diff(f,rgba) for f in defaults)
        assert default_delta>.03,(eid,"default intensity not visible",default_delta)
        diffs=[pixel_diff(f,rgba) for f in frames];delta=max(diffs);a=frames[int(np.argmax(diffs))]
        temporal=max(pixel_diff(frames[i],frames[i+1]) for i in range(len(frames)-1))
        assert delta>.08,(eid,"no visible effect",delta)
        if eid not in STATIC:assert temporal>.02,(eid,"no temporal change",temporal)
        assert np.min(a[:,:,3])>=254,(eid,"opaque alpha changed")
        param_metrics={}
        for i,p in enumerate(params[1:],1):
            lo=strong.copy();hi=strong.copy();mid=strong.copy();lo[i]=p["min"];hi[i]=p["max"];mid[i]=p["min"]+(p["max"]-p["min"])*(.137 if p["key"]=="angle" else .5)
            change=max(pixel_diff(render(t,lo),render(t,v)) for t in (.13,.68) for v in (mid,hi))
            assert change>.015,(eid,"knob has no effect",p["key"],change)
            param_metrics[p["key"]]=round(change,4)
        # Aspect-ratio and floating-point range smoke: no NaN/Inf, maintain finite alpha.
        landscape=np.asarray(Image.fromarray(rgba).resize((320,180))).astype(np.float32)/255.0
        landscape[:,:,3]=np.linspace(0,1,320)[None,:]
        wide=render_factory(dev,shader,landscape,"rgba16float")
        w=wide(.46,strong)
        assert np.isfinite(w).all(),(eid,"nonfinite wide frame")
        assert np.min(w[:,:,3])>=-0.0001 and np.max(w[:,:,3])<=1.001,(eid,"invalid alpha")
        # The native GPU catalogue's flat-space probe, center of an 8x8 RGBA16Float tile.
        probes=[]
        active_params={"amount":100.0}
        if "phase" in keys:active_params["phase"]=15.0
        if "radius" in keys:active_params["radius"]=10.0
        if "speed" in keys:active_params["speed"]=65.0
        active_vals=[active_params.get(key,v) for key,v in zip(keys,vals)]
        for color,basevals,at,label in [
            ([.18,.18,.18,1],vals,"default","default grey"),
            ([.18,.18,.18,1],[float(p["min"]) for p in params],"min","min grey"),
            ([.18,.18,.18,1],[float(p["max"]) for p in params],"max","max grey"),
            ([.12,.22,.35,.42],[0.0]+vals[1:],"default","zero on translucent color"),
            ([.08,.23,.46,1],active_vals,"default","active settings on color")]:
            fixture_render=render_factory(dev,shader,np.tile(color,(8,8,1)),"rgba16float")
            got=fixture_render(0,basevals,0)[4,4].astype(float)
            assert np.isfinite(got).all()
            txt={"name":label,"input":[float(x) for x in color],"expect":[round(float(x),6) for x in got]}
            if at!="default":txt["at"]=at
            if label.startswith("zero"):txt["params"]={"amount":0}
            if label.startswith("active"):txt["params"]=active_params
            probes.append(txt)
        fixture_file=path/"fixtures.toml"
        if args.write_fixtures:
            strings=[]
            for p in probes:
                rows=["[[probe]]","name = "+json.dumps(p["name"])]
                if "at" in p:rows.append("at = "+json.dumps(p["at"]))
                if "params" in p:rows.append("params = { "+", ".join(f"{k} = {float(v):.6f}" for k,v in p["params"].items())+" }")
                rows+=["input = "+str(p["input"]),"expect = "+str(p["expect"])]
                strings.append("\n".join(rows))
            fixture_file.write_text("# Host RGBA16Float shader probe at time 0, 8x8 center. Native Android not tested.\n\n"+"\n\n".join(strings)+"\n")
        else:
            pinned=tomllib.loads(fixture_file.read_text())["probe"]
            assert len(pinned)==len(probes)
            for old,new in zip(pinned,probes):
                want=np.asarray(old["expect"])
                got=np.asarray(new["expect"])
                assert np.all(np.abs(want-got)<=old.get("tolerance",.004)*np.maximum(np.abs(want),.01)),(eid,old["name"],want,got)
        entry={"effect":"capcraft."+eid,"zero_intensity_max_error_8bit":error,"mean_pixel_change_8bit":round(delta,4),
               "default_mean_pixel_change_8bit":round(default_delta,4),"temporal_change_8bit":round(temporal,4),"parameter_response_8bit":param_metrics,
               "landscape_float_finite":True,"opaque_alpha_preserved":True,"rgba16f_fixture_probes":len(probes)}
        metrics.append(entry)
        print("PASS",entry,flush=True)
        entries.append((cfg["effect"]["name"],Image.fromarray(a,"RGBA").convert("RGB")))
    pair_diffs=[(pixel_diff(np.array(a),np.array(b)),na,nb) for i,(na,a) in enumerate(entries[1:]) for nb,b in entries[i+2:]]
    closest=min(pair_diffs);assert closest[0]>.10,("indistinguishable effect previews",closest)
    print("Closest distinct preview pair:",closest,flush=True)
    # Render source and actual filtered frames in an inspection contact sheet.
    sw,sh=180,285;cols=5;rows=(len(entries)+cols-1)//cols
    sheet=Image.new("RGB",(sw*cols,sh*rows),(13,19,33));d=ImageDraw.Draw(sheet)
    try:label_font=ImageFont.truetype("DejaVuSans-Bold.ttf",15)
    except OSError:label_font=ImageFont.load_default()
    for i,(label,im) in enumerate(entries):
        x=(i%cols)*sw;y=(i//cols)*sh
        sheet.paste(im.resize((sw-16,246)),(x+8,y+8))
        text_font=label_font
        try:
            for font_size in range(15,9,-1):
                text_font=ImageFont.truetype("DejaVuSans-Bold.ttf",font_size)
                if d.textlength(label,font=text_font)<sw-16:break
        except OSError:pass
        d.text((x+8,y+260),label,font=text_font,fill=(236,241,247))
    sheet.save(args.out/"effect-preview.png")
    (args.out/"metrics.json").write_text(json.dumps({"test":"host actual WGSL shaders", "adapter":dict(dev.adapter.info),"packages":metrics,"closest_preview_pair":{"mean_pixel_difference_8bit":closest[0],"names":closest[1:]}},indent=2,default=str)+"\n")
    print(f"{len(metrics)}/{len(IDS)} shaders passed; host GPU only, not on-device verification.",flush=True)
if __name__=="__main__":main()
