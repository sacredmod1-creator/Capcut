"""Compile and render exact native shader host contract on host WebGPU.
Requires wgpu==0.30.0, numpy. No Android performance or parity claims.
"""
from pathlib import Path
import argparse, re, struct, tomllib, numpy as np
import wgpu
from wgpu.utils import get_default_device
ROOT=Path(__file__).resolve().parent.parent
RUST=(ROOT/'src/crates/concat-effects/src/shader.rs').read_text()
def part(k):
    return re.search(r'const '+k+r': &str = r#"(.*?)"#;',RUST,re.S).group(1)
TRANS='mosaic-reveal diagonal-slice shutter-slice water-drop-reveal prismatic-shift page-peel'.split()
LOOKS='copper-dawn mint-editorial silver-rain rose-matte'.split()
def pipeline(dev,path,trans):
    names=['TRANSITION_HEAD','TRANSITION_SAMPLE_LINEAR'] if trans else ['EFFECT_HEAD','EFFECT_SAMPLE_LINEAR','EFFECT_SAMPLE_PREMULTIPLIED']
    names+=['BASICS','FORMAT2_BASICS','LINEAR_LIBRARY','VERTEX','TRANSITION_FRAGMENT_LINEAR' if trans else 'EFFECT_FRAGMENT_LINEAR']
    shader=dev.create_shader_module(code=(path/'effect.wgsl').read_text()+'\n'+'\n'.join(map(part,names)))
    return dev.create_render_pipeline(layout='auto',vertex={'module':shader,'entry_point':'vs_main'},fragment={'module':shader,'entry_point':'fs_main','targets':[{'format':'rgba16float'}]},primitive={'topology':'triangle-list'})
def render(dev,pipe,a,b,p,knob):
    h,w=a.shape[:2];stride=w*8
    def tex(arr):
        t=dev.create_texture(size=(w,h,1),format='rgba16float',usage=wgpu.TextureUsage.TEXTURE_BINDING|wgpu.TextureUsage.COPY_DST)
        dev.queue.write_texture({'texture':t},arr.astype(np.float16).tobytes(),{'bytes_per_row':stride,'rows_per_image':h},(w,h,1))
        return t.create_view()
    samp=dev.create_sampler(mag_filter='linear',min_filter='linear',address_mode_u='clamp-to-edge',address_mode_v='clamp-to-edge')
    entries=[{'binding':0,'resource':tex(a)},{'binding':1,'resource':samp}]
    if b is not None: entries += [{'binding':2,'resource':tex(b)},{'binding':3,'resource':samp}]
    bg=dev.create_bind_group(layout=pipe.get_bind_group_layout(0),entries=entries)
    frame=[w,h,0,p] if b is not None else [w,h,0,1,0,0,0,0]
    fb=dev.create_buffer_with_data(data=struct.pack('<'+'f'*len(frame),*frame),usage=wgpu.BufferUsage.UNIFORM)
    pb=dev.create_buffer_with_data(data=struct.pack('<4f',knob,0,0,0),usage=wgpu.BufferUsage.UNIFORM)
    bg1=dev.create_bind_group(layout=pipe.get_bind_group_layout(1),entries=[{'binding':0,'resource':{'buffer':fb}},{'binding':1,'resource':{'buffer':pb}}])
    target=dev.create_texture(size=(w,h,1),format='rgba16float',usage=wgpu.TextureUsage.RENDER_ATTACHMENT|wgpu.TextureUsage.COPY_SRC)
    enc=dev.create_command_encoder();r=enc.begin_render_pass(color_attachments=[{'view':target.create_view(),'resolve_target':None,'load_op':'clear','store_op':'store','clear_value':(0,0,0,0)}])
    r.set_pipeline(pipe);r.set_bind_group(0,bg);r.set_bind_group(1,bg1);r.draw(3);r.end();dev.queue.submit([enc.finish()])
    return np.frombuffer(dev.queue.read_texture({'texture':target},{'bytes_per_row':stride,'rows_per_image':h},(w,h,1)),dtype=np.float16).reshape(h,w,4).astype(float)
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--write-fixtures',action='store_true');args=ap.parse_args()
    dev=get_default_device();print(dev.adapter.info)
    y,x=np.mgrid[0:96,0:64]; x=x/63;y=y/95
    a=np.stack([x,y,0.2+0.3*x,np.ones_like(x)],-1).astype(np.float16)
    b=np.stack([1-y,0.3*x,1-x,np.ones_like(x)],-1).astype(np.float16)
    def delta(x,y):return np.mean(np.abs(x-y))
    for key in TRANS+LOOKS:
        trans=key in TRANS
        path=ROOT/'src/crates/concat-effects/packages'/('capcraft.'+key)
        cfg=tomllib.loads((path/'effect.toml').read_text())
        knob=cfg['param'][0]; pipe=pipeline(dev,path,trans)
        mid=lambda p,k: render(dev,pipe,a,b if trans else None,p,k)
        if trans:
            assert np.max(np.abs(mid(0,55)-a))<.002 and np.max(np.abs(mid(1,55)-b))<.002,key
            frames=[mid(p,55) for p in (.25,.5,.75)]
            assert delta(frames[1],a)>.01 and delta(frames[1],b)>.01,key
            assert delta(frames[0],frames[2])>.01,key
        else:
            assert np.max(np.abs(mid(0,0)-a))<.002,key
            frames=[mid(0,70),mid(0,100)]
            assert delta(frames[0],a)>.004,key
        response=delta(mid(.45,0),mid(.45,100))
        assert response>.001,key
        for f in frames:assert np.isfinite(f).all() and np.max(np.abs(f[:,:,3]-1))<.002,key
        probes=[]
        for title,k,p,at in [('default',knob['default'],.37,'default'),('minimum',knob['min'],.55,'min'),('maximum',knob['max'],.67,'max')]:
            aa=[.6,.35,.25,1]; bb=[.08,.22,.55,1]
            result=render(dev,pipe,np.tile(aa,(8,8,1)),np.tile(bb,(8,8,1)) if trans else None,p,k)[4,4]
            probes.append((title,at,aa,bb,p,result))
        f=path/'fixtures.toml'
        if args.write_fixtures:
            lines=['# Exact native host shader, RGBA16F center pixel.']
            for title,at,aa,bb,p,result in probes:
                lines+=['','[[probe]]',f'name = "{title}"',f'at = "{at}"',f'input = {aa}']
                if trans:lines += [f'to = {bb}',f'progress = {p}']
                lines += [f'expect = {[round(float(v),6) for v in result]}']
            f.write_text('\n'.join(lines)+'\n')
        else:
            for old,new in zip(tomllib.loads(f.read_text())['probe'],probes):
                assert np.max(np.abs(np.array(old['expect'])-new[-1]))<.002,key
        print(f'PASS {key}: parameter response {response:.5f}; frame/alpha/probe validation')
if __name__=='__main__':main()
