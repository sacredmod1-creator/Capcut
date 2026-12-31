struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let bend=sin(3.14159265*p)*params.detail*0.0011;
    let off=vec2<f32>(bend,0.0);
    let a=mix(from_at(uv-off),to_at(uv+off),p);
    let b=mix(from_at(uv),to_at(uv),p);
    let c=mix(from_at(uv+off),to_at(uv-off),p);
    return vec4<f32>(a.r,b.g,c.b,b.a);
    
}
