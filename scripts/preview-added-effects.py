"""Portable GPU shader smoke test, not the phone's full native compositor.
pip install wgpu==0.30.0 pillow numpy ; python scripts/preview-added-effects.py
No proprietary source footage. Uses an original generated test card.
"""
from pathlib import Path
import argparse, json, struct, tomllib
import numpy as np
from PIL import Image,ImageDraw,ImageFont
import wgpu
from wgpu.utils import get_default_device
ROOT=Path(__file__).resolve().parent.parent
IDS=["beat-punch","directional-streak","storm-bolt","mist-drift","embers","perspective-swing"]
W,H=320,480
def source():
    # Original silhouette scene with clear contrast/edges, not a copied photo.
    x,y=np.meshgrid(np.linspace(0,1,W),np.linspace(0,1,H))
    bg=np.empty((H,W,4),np.uint8)
    bg[:,:,:3]=np.stack([25+40*x+18*y,50+40*x+42*y,80+75*x+30*y],axis=-1).astype(np.uint8)
    bg[:,:,3]=255
    im=Image.fromarray(bg,"RGBA");d=ImageDraw.Draw(im)
    d.ellipse((65,55,252,242),fill=(232,173,86,255),outline=(251,226,169,255),width=3)
    d.polygon([(0,285),(85,195),(170,285),(236,155),(320,260),(320,480),(0,480)],fill=(24,39,58,255))
    d.polygon([(0,340),(70,279),(125,302),(210,230),(320,316),(320,480),(0,480)],fill=(15,26,44,255))
    for i in range(0,W,23):d.line((i,361,i-28,470),fill=(104,153,174,255),width=2)
    d.rounded_rectangle((18,350,302,460),radius=12,fill=(11,20,32,255),outline=(202,222,237,255),width=2)
    try:font=ImageFont.truetype("DejaVuSans-Bold.ttf",24);small=ImageFont.truetype("DejaVuSans.ttf",13)
    except OSError:font=ImageFont.load_default();small=font
    d.text((34,369),"CAPCRAFT",font=font,fill=(225,239,249,255))
    d.text((34,410),"ORIGINAL EFFECT TEST",font=small,fill=(115,191,214,255))
    return np.array(im)
HEAD=r"""
struct Frame { size:vec2<f32>, time:f32, intensity:f32, clip_time:f32, clip_length:f32 }
@group(0) @binding(0) var source_texture:texture_2d<f32>;
@group(0) @binding(1) var source_sampler:sampler;
@group(1) @binding(0) var<uniform> frame:Frame;
@group(1) @binding(1) var<uniform> params:Params;
fn sample(uv:vec2<f32>)->vec4<f32>{return textureSampleLevel(source_texture,source_sampler,uv,0.0);}
fn hash(p: vec2<f32>, seed: f32) -> f32 {
    var h = bitcast<u32>(p.x) ^ (bitcast<u32>(p.y) * 0x9e3779b9u) ^ (bitcast<u32>(seed) * 0x85ebca6bu);
    h = (h ^ (h >> 16u)) * 0x7feb352du;
    h = (h ^ (h >> 15u)) * 0x846ca68bu;
    h = h ^ (h >> 16u);
    return f32(h >> 8u) / 16777216.0;
}
struct Vert { @builtin(position) position:vec4<f32>, @location(0) uv:vec2<f32> }
@vertex fn vs(@builtin(vertex_index) vi:u32)->Vert {
 var pos=array<vec2<f32>,3>(vec2<f32>(-1.0,-1.0),vec2<f32>(3.0,-1.0),vec2<f32>(-1.0,3.0));
 var v:Vert;v.position=vec4<f32>(pos[vi],0.0,1.0);v.uv=vec2<f32>((pos[vi].x+1.0)*0.5,(1.0-pos[vi].y)*0.5);return v;
}
@fragment fn fs(v:Vert)->@location(0) vec4<f32>{return effect(v.uv);}
"""
def main():
    parser=argparse.ArgumentParser();parser.add_argument("--out",type=Path,default=Path("effect-preview-output"));out=parser.parse_args().out
    out.mkdir(parents=True,exist_ok=True)
    dev=get_default_device();print("Software rendering adapter:",dev.adapter.info,flush=True)
    rgba=source();base=rgba.copy()
    tex=dev.create_texture(size=(W,H,1),format="rgba8unorm",usage=wgpu.TextureUsage.TEXTURE_BINDING|wgpu.TextureUsage.COPY_DST)
    dev.queue.write_texture({"texture":tex},rgba.tobytes(),{"bytes_per_row":W*4,"rows_per_image":H},(W,H,1))
    sampler=dev.create_sampler(mag_filter="linear",min_filter="linear",address_mode_u="clamp-to-edge",address_mode_v="clamp-to-edge")
    metrics=[];rendered=[]
    for eid in IDS:
        p=ROOT/"src/crates/concat-effects/packages"/("capcraft."+eid)
        m=tomllib.loads((p/"effect.toml").read_text());params=m["param"]
        shader=dev.create_shader_module(code=HEAD+(p/"effect.wgsl").read_text())
        pipeline=dev.create_render_pipeline(layout="auto",vertex={"module":shader,"entry_point":"vs"},fragment={"module":shader,"entry_point":"fs","targets":[{"format":"rgba8unorm"}]},primitive={"topology":"triangle-list"})
        bg0=dev.create_bind_group(layout=pipeline.get_bind_group_layout(0),entries=[{"binding":0,"resource":tex.create_view()},{"binding":1,"resource":sampler}])
        def render(t,amount):
            values=[float(q["default"]) for q in params];values[0]=amount
            # uniform buffer lengths padded to 16 bytes
            fb=dev.create_buffer_with_data(data=struct.pack("<8f",W,H,t,1,t,4,0,0),usage=wgpu.BufferUsage.UNIFORM)
            pb=dev.create_buffer_with_data(data=struct.pack("<4f",*(values+[0.0]*(4-len(values)))),usage=wgpu.BufferUsage.UNIFORM)
            bg=dev.create_bind_group(layout=pipeline.get_bind_group_layout(1),entries=[{"binding":0,"resource":{"buffer":fb}},{"binding":1,"resource":{"buffer":pb}}])
            target=dev.create_texture(size=(W,H,1),format="rgba8unorm",usage=wgpu.TextureUsage.RENDER_ATTACHMENT|wgpu.TextureUsage.COPY_SRC)
            enc=dev.create_command_encoder();pass_=enc.begin_render_pass(color_attachments=[{"view":target.create_view(),"resolve_target":None,"load_op":"clear","store_op":"store","clear_value":(0,0,0,1)}])
            pass_.set_pipeline(pipeline);pass_.set_bind_group(0,bg0);pass_.set_bind_group(1,bg);pass_.draw(3);pass_.end();dev.queue.submit([enc.finish()])
            raw=dev.queue.read_texture({"texture":target},{"bytes_per_row":W*4,"rows_per_image":H},(W,H,1))
            return np.frombuffer(raw,dtype=np.uint8).reshape(H,W,4).copy()
        zero=render(0.23,0)
        error=int(np.max(np.abs(zero.astype(int)-base.astype(int))))
        assert error<=1,(eid,"zero amount not identity",error)
        t=.24 if eid=="storm-bolt" else .12 if eid=="beat-punch" else .72
        a=render(t,100);b=render(t+.36,100)
        delta=float(np.abs(a.astype(float)-base.astype(float)).mean())
        temporal=float(np.abs(a.astype(float)-b.astype(float)).mean())
        assert delta>.05,(eid,"no visible change",delta)
        if eid!="directional-streak":assert temporal>.015,(eid,"no motion",temporal)
        assert np.min(a[:,:,3])>=254,(eid,"opaque alpha unexpectedly changed")
        metrics.append({"effect":eid,"zero_amount_max_error_8bit":error,"mean_pixel_change":round(delta,3),"temporal_change":round(temporal,3)})
        rendered.append((m["effect"]["name"],Image.fromarray(a,"RGBA").convert("RGB")))
        print("PASS",metrics[-1],flush=True)
    # Compare source plus each actual rendered shader.
    sheet=Image.new("RGB",(4*200,2*334),(12,21,32));d=ImageDraw.Draw(sheet)
    try:font=ImageFont.truetype("DejaVuSans-Bold.ttf",15)
    except OSError:font=ImageFont.load_default()
    tiles=[("ORIGINAL",Image.fromarray(base).convert("RGB"))]+rendered
    for k,(label,im) in enumerate(tiles):
        x=(k%4)*200;y=(k//4)*334;sheet.paste(im.resize((192,288)),(x+4,y+5));d.text((x+7,y+300),label,font=font,fill=(234,245,250))
    sheet.save(out/"effect-preview.png");(out/"metrics.json").write_text(json.dumps(metrics,indent=2))
    print("6/6 generated shader pipelines render; host software GPU only (not Android).",flush=True)
if __name__=="__main__":main()
