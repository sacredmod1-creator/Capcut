struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let shadows=1.0-smoothstep(0.02,0.52,y);
    let grade=mix(vec3<f32>(y),c.rgb,0.86)*vec3<f32>(1.04,0.97,1.02)+vec3<f32>(0.03,0.016,0.027)*shadows;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
