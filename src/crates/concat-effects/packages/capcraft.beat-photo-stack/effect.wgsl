struct Params { detail: f32 }
fn stylized_cut(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let t=smoothstep(0.05,0.86,p);
    let s=max(t,0.01);
    let b=sin(3.14159265*t)*params.detail*0.0012;
    let q=(uv-0.5)/s+0.5;
    let d=max(abs(q.x-0.5),abs(q.y-0.5));
    let qa=q+vec2<f32>(b,-b);
    let qb=q-vec2<f32>(b,-b);
    let m=1.0-smoothstep(0.48,0.5,d);
    let ma=1.0-smoothstep(0.48,0.5,max(abs(qa.x-0.5),abs(qa.y-0.5)));
    let mb=1.0-smoothstep(0.48,0.5,max(abs(qb.x-0.5),abs(qb.y-0.5)));
    let a=from_at(uv);
    let back=mix(mix(a,to_at(qa)*vec4<f32>(0.7,0.7,0.7,1.0),ma*0.7),to_at(qb)*vec4<f32>(0.84,0.84,0.84,1.0),mb*0.8);
    return mix(back,to_at(q),m);
    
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
