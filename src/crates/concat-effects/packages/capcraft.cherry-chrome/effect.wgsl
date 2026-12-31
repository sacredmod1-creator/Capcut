struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let r=max(c.r-max(c.g,c.b),0.0);
    let grade=mix(vec3<f32>(y),c.rgb,0.90)+r*vec3<f32>(0.38,-0.19,0.17);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
