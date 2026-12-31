struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let pulse=sin(p*3.14159265);
    let c=mix(from_at(uv),to_at(uv),p);
    let gain=exp2(params.detail*0.015*pulse*(0.7+0.3*cos(uv.x*3.14159265)));
    return vec4<f32>(c.rgb*gain,c.a);
    
}
