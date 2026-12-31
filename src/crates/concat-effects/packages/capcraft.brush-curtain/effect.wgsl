struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let rip=sin(uv.y*50.0)*0.017+sin(uv.y*117.0)*0.007;
    let d=uv.x+rip*(0.3+params.detail*0.018);
    let edge=p*1.17-0.085;
    let m=1.0-smoothstep(edge-0.018,edge+0.018,d);
    return mix(from_at(uv),to_at(uv),m);
    
}
