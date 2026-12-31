struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let q=uv-0.5;
    let angle=atan2(q.y,q.x)+3.14159265;
    let n=5.0+floor(params.detail*0.06);
    let seg=floor(angle*n/6.2831853);
    let a=(seg+0.5)*6.2831853/n;
    let lag=fract(seg*0.618)*0.22;
    let t=clamp((p-lag)/(1.0-lag),0.0,1.0);
    let displacement=vec2<f32>(cos(a),sin(a))*t*(0.45+params.detail*0.006);
    let src=uv-displacement;
    let inside=step(0.0,src.x)*step(src.x,1.0)*step(0.0,src.y)*step(src.y,1.0);
    let mask=inside*(1.0-smoothstep(0.62,1.0,t));
    return mix(to_at(uv),from_at(src),mask);
    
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
