struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let w=smoothstep(0.15,0.85,y);
    let grade=c.rgb*(1.0-0.15*w)+vec3<f32>(0.12,0.064,0.015)*w;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
