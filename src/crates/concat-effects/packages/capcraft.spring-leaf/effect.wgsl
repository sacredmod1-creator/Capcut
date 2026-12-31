struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let g=max(c.g-max(c.r*0.92,c.b),0.0);
    let grade=c.rgb+g*vec3<f32>(-0.25,0.28,0.38);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
