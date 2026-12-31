struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let edge=p*1.22-0.11;
    let wave=0.027*sin(uv.y*90.0);
    let m=1.0-smoothstep(edge-0.025,edge+0.025,uv.y+wave);
    let off=vec2<f32>(exp(-pow(abs((uv.y-edge)/0.12),2.0))*params.detail*0.0015*sin(uv.y*100.0),0.0);
    let a=from_at(uv+off);
    let b=to_at(uv-off);
    return mix(a,b,m);
    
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
