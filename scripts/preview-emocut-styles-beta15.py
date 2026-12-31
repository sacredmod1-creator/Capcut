"""Compile and render exact native shader host contract on host WebGPU.
Requires wgpu==0.30.0, numpy. No Android performance or parity claims.
"""
from pathlib import Path
import argparse, re, struct, tomllib, json, numpy as np
from PIL import Image, ImageDraw, ImageFont
import wgpu
from wgpu.utils import get_default_device
ROOT=Path(__file__).resolve().parent.parent
RUST=(ROOT/'src/crates/concat-effects/src/shader.rs').read_text()
def part(k):
    return re.search(r'const '+k+r': &str = r#"(.*?)"#;',RUST,re.S).group(1)
TRANS=['diamond-zoom-cut', 'cross-split-cut', 'glare-band-cut', 'rose-leak-dissolve', 'whip-motion-blur-cut', 'slow-negative-dissolve', 'rgb-prism-cut', 'solar-luma-cut']
LOOKS=['teal-orange-soft', 'vintage-faded-print', 'silver-noir-crisp', 'monochrome-infrared', 'cinematic-highlight-shoulder', 'red-hue-isolation', 'blue-hue-isolation', 'gold-hue-isolation']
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
    ap=argparse.ArgumentParser();ap.add_argument('--write-fixtures',action='store_true');ap.add_argument('--out',type=Path,default=Path('/tmp/emocut-beta6-style-preview'));args=ap.parse_args();args.out.mkdir(parents=True,exist_ok=True)
    dev=get_default_device();print(dev.adapter.info)
    y,x=np.mgrid[0:96,0:64]; x=x/63;y=y/95
    a=np.stack([x,y,0.2+0.3*x,np.ones_like(x)],-1).astype(np.float16)
    b=np.stack([1-y,0.3*x,1-x,np.ones_like(x)],-1).astype(np.float16)
    # Original test cards with edges, colors and text to catch spatial shader no-ops.
    def make_card(n):
        im=Image.new('RGB',(160,240),(25,40,72) if n==0 else (78,50,38))
        d=ImageDraw.Draw(im)
        cols=[(238,177,95),(66,180,132),(183,75,110),(80,128,232)]
        d.ellipse((25 if n==0 else 75,20,110 if n==0 else 150,105),fill=cols[n])
        d.polygon([(0,150),(65,70),(106,130),(159,100),(159,239),(0,239)],fill=cols[n+2])
        for j in range(8,160,16):
            d.line((j,144,160-j,230),fill=(235,227,209),width=2)
        for i,color in enumerate([(40,180,33),(28,170,187),(195,36,62),(235,170,82),(174,174,174)]):
            d.rectangle((8+i*30,156,34+i*30,179),fill=color)
        d.rectangle((12,187,148,227),fill=(16,19,29),outline=(232,223,203))
        d.text((23,200),'EMOCUT '+('A' if n==0 else 'B'),fill=(255,255,255))
        rgba=np.asarray(im.convert('RGBA')).astype(np.float32)/255
        rgba[:,:,:3]=np.where(rgba[:,:,:3]<=.04045,rgba[:,:,:3]/12.92,((rgba[:,:,:3]+.055)/1.055)**2.4)
        return rgba
    def display(im):
        c=np.clip(im[:,:,:3],0,1)
        c=np.where(c<=.0031308,c*12.92,1.055*c**(1/2.4)-.055)
        return Image.fromarray(np.rint(c*255).astype(np.uint8),'RGB')
    card_a,card_b=make_card(0),make_card(1)
    tiles=[]; metrics=[]; results=[]
    def delta(x,y):return np.mean(np.abs(x-y))
    for key in TRANS+LOOKS:
        trans=key in TRANS
        path=ROOT/'src/crates/concat-effects/packages'/('capcraft.'+key)
        cfg=tomllib.loads((path/'effect.toml').read_text())
        knob=cfg['param'][0]; pipe=pipeline(dev,path,trans)
        mid=lambda p,k: render(dev,pipe,a,b if trans else None,p,k)
        if trans:
            assert np.max(np.abs(mid(0,55)-a))<.002 and np.max(np.abs(mid(1,55)-b))<.002,key
            assert delta(mid(.01,55),a)<.012 and delta(mid(.99,55),b)<.012,(key,'near-end continuity')
            frames=[mid(p,55) for p in (.25,.5,.75)]
            assert delta(frames[1],a)>.01 and delta(frames[1],b)>.01,key
            assert delta(frames[0],frames[2])>.01,key
        else:
            assert np.max(np.abs(mid(0,0)-a))<.002,key
            frames=[mid(0,70),mid(0,100)]
            assert delta(frames[0],a)>.004,key
        visual=render(dev,pipe,card_a,card_b if trans else None,.45,knob['default'])
        response=delta(render(dev,pipe,card_a,card_b if trans else None,.45,0),render(dev,pipe,card_a,card_b if trans else None,.45,100))
        assert response>.001,key
        alpha_a=card_a.copy();alpha_a[:,:,3]=np.linspace(0,1,alpha_a.shape[1])[None,:]
        alpha_b=card_b.copy();alpha_b[:,:,3]=np.linspace(1,0,alpha_b.shape[1])[None,:]
        alpha_frame=render(dev,pipe,alpha_a,alpha_b if trans else None,.45,100)
        assert np.isfinite(alpha_frame).all() and alpha_frame[:,:,3].min()>=0 and alpha_frame[:,:,3].max()<=1.002,key
        if not trans:assert np.max(np.abs(alpha_frame[:,:,3]-alpha_a[:,:,3]))<.002,key
        results.append((key,trans,visual))
        tiles.append((cfg['effect']['name'],display(visual)))
        metrics.append({'id':cfg['effect']['id'],'kind':cfg['effect']['kind'],'parameter_mean_delta':float(response),'endpoint_or_zero_amount_identity':True,'fixture_probes':3})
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
            pinned=tomllib.loads(f.read_text())['probe'];assert len(pinned)==len(probes),key
            for old,new in zip(pinned,probes):
                assert np.max(np.abs(np.array(old['expect'])-new[-1]))<.002,key
        print(f'PASS {key}: parameter response {response:.5f}; frame/alpha/probe validation')
    for i,(name,trans,v) in enumerate(results):
        for name2,trans2,v2 in results[:i]:
            if trans==trans2:
                assert delta(v,v2)>.0005,(name,name2,'near alias')
    tiles=[('Original A',display(card_a)),('Original B',display(card_b))]+tiles
    w,h=172,268;cols=6;rows=(len(tiles)+cols-1)//cols
    sheet=Image.new('RGB',(w*cols,h*rows),(16,20,32));draw=ImageDraw.Draw(sheet)
    font=ImageFont.load_default()
    for index,(label,tile) in enumerate(tiles):
        x=(index%cols)*w;y=(index//cols)*h
        sheet.paste(tile,(x+6,y+6));draw.text((x+6,y+249),label,fill=(238,237,247),font=font)
    sheet.save(args.out/'native-style-preview.png')
    (args.out/'metrics.json').write_text(json.dumps({'adapter':dict(dev.adapter.info),'packages':metrics},indent=2,default=str))
    print(f"{len(metrics)} distinct native shader pipelines; {sum(x['fixture_probes'] for x in metrics)} pinned probes. Host renderer only.")
if __name__=='__main__':main()
