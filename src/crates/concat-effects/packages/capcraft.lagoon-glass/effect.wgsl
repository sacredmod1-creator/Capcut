struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let q=max(min(c.g,c.b)-c.r,0.0)+max(c.b-max(c.r,c.g),0.0)*0.6;
    let grade=c.rgb+q*vec3<f32>(-0.2,0.45,0.24);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
