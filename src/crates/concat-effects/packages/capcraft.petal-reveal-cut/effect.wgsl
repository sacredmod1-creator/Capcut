struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let q=uv-0.5;
    let angle=atan2(q.y,q.x);
    let n=3.0+floor(params.detail*0.07);
    let r=length(q)/(0.7071*(0.72+0.28*abs(cos(angle*n*0.5))));
    let edge=p*1.55-0.04;
    let m=1.0-smoothstep(edge-0.02,edge+0.02,r);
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
