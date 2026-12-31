struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let v=clamp(luma(from_at(uv).rgb),0.0,1.0);
    let w=0.025+params.detail*0.002;
    let edge=p*(1.0+2.0*w)-w;
    let m=smoothstep(1.0-v-w,1.0-v+w,edge);
    return mix(from_at(uv),to_at(uv),m);
    
}
