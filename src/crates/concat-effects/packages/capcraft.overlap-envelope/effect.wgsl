struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let q=uv-0.5;
    let d=max(abs(q.x),abs(q.y))+abs(q.x-q.y)*0.32;
    let edge=p*1.25-0.08;
    let m=1.0-smoothstep(edge-0.025,edge+0.025,d);
    let crease=exp(-pow(abs((d-edge)/0.03),2.0))*sin(p*3.14159265);
    let at=uv+q*crease*params.detail*0.0012;
    let c=mix(from_at(at),to_at(uv),m);
    return vec4<f32>(c.rgb*(1.0-0.35*crease),c.a);
    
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
