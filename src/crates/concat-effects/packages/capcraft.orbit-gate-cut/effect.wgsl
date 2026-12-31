struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let q=uv-0.5;
    let r=length(q)/0.7071;
    let a=atan2(q.y,q.x);
    let curve=0.13*cos(a-p*6.2831853*(0.15+params.detail*0.009));
    let d=1.0-r+curve;
    let edge=p*1.35-0.175;
    let m=1.0-smoothstep(edge-0.02,edge+0.02,d);
    return mix(from_at(uv),to_at(uv),m);
    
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
