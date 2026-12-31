struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let red=max(c.r-max(c.g,c.b),0.0);
    let grade=mix(vec3<f32>(y)*vec3<f32>(0.85,0.91,1.1),c.rgb,0.65)*0.86+red*vec3<f32>(0.50,-0.09,-0.08);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
