struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let band=floor(uv.x*3.0);
    let delay=abs(band-1.0)*0.13;
    let t=clamp((p-delay)/(1.0-delay),0.0,1.0);
    let shift=sin(t*3.14159265)*(0.04+params.detail*0.002);
    let dir=select(-1.0,1.0,band==1.0);
    let a=from_at(uv+vec2<f32>(0.0,shift*dir));
    let b=to_at(uv-vec2<f32>(0.0,shift*dir));
    let seam=1.0-0.4*exp(-pow(abs(fract(uv.x*3.0)-0.5)/0.5,8.0))*sin(p*3.14159265);
    let c=mix(a,b,smoothstep(0.2,0.8,t));
    return vec4<f32>(c.rgb*seam,c.a);
    
}

// Blend only the tiny edge intervals for continuous entry and exit.
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    let p=clamp(progress,0.0,1.0);
    if(p<=0.0){return from_at(uv);}
    if(p>=1.0){return to_at(uv);}
    let result=stylized_cut(uv,p);
    let entry=mix(from_at(uv),result,smoothstep(0.0,0.07,p));
    return mix(entry,to_at(uv),smoothstep(0.93,1.0,p));
}
