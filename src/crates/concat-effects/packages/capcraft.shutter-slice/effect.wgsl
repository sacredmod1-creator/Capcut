struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let n=3.0+floor(params.detail*0.17);
    let row=floor(uv.y*n);
    let t=clamp((p-0.18*fract(row*0.618))*1.23,0.0,1.0);
    let x=select(uv.x,1.0-uv.x,fract(row*0.5)>0.1);
    let u=vec2<f32>(select(uv.x-t,uv.x+t,fract(row*0.5)>0.1),uv.y);
    let v=vec2<f32>(select(uv.x+1.0-t,uv.x-1.0+t,fract(row*0.5)>0.1),uv.y);
    return mix(from_at(u),to_at(v),1.0-smoothstep(t-0.015,t+0.015,x));
    
}
