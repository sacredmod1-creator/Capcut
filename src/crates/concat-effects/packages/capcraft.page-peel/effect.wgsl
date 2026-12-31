struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let edge=p*1.32-0.16;
    let d=uv.x+0.16*pow(uv.y-0.5,2.0);
    let v=d-edge;
    let bend=exp(-pow(v/0.075,2.0));
    let q=vec2<f32>(uv.x+bend*params.detail*0.0008,uv.y);
    let m=1.0-smoothstep(-0.018,0.018,v);
    let a=from_at(q);
    let b=to_at(uv);
    let c=mix(a,b,m);
    let shade=1.0-0.38*bend*params.detail*0.01;
    return vec4<f32>(c.rgb*shade,c.a);
    
}
