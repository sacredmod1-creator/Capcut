struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let blue=max(c.b-c.r,0.0);
    let warm=max(c.r-c.b,0.0);
    let grade=c.rgb+blue*vec3<f32>(-0.10,0.25,0.05)+warm*vec3<f32>(0.10,0.08,-0.06);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
