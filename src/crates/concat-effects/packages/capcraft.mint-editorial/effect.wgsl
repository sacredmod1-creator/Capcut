struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let green=max(c.g-max(c.r,c.b),0.0);
    let grade=mix(vec3<f32>(y),c.rgb,0.88)+vec3<f32>(-0.12,0.07,0.11)*green+vec3<f32>(0.008,0.017,0.014)*smoothstep(0.08,0.7,y);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
