struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let g=max(c.g-max(c.r,c.b),0.0);
    let grade=c.rgb+g*vec3<f32>(0.85,-0.20,-0.05);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
