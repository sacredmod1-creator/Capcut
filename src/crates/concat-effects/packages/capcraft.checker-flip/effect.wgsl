struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let n=4.0+floor(params.detail*0.12);
    let cell=floor(uv*n);
    let local=fract(uv*n);
    let t=clamp((p-0.12*fract((cell.x+cell.y)*0.5))/0.88,0.0,1.0);
    let scale=abs(cos(t*3.14159265));
    let q=(cell+vec2<f32>((local.x-0.5)/max(scale,0.05)+0.5,local.y))/n;
    let src=select(from_at(q),to_at(q),t>=0.5);
    let back=mix(from_at(uv),to_at(uv),p);
    return mix(back,src,smoothstep(0.0,0.025,scale*0.5-abs(local.x-0.5)));
    
}
