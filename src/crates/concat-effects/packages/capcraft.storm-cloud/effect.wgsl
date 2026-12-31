struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let shade=1.0-0.22*exp(-pow((y-0.22)/0.34,2.0));
    let grade=mix(vec3<f32>(y)*vec3<f32>(0.88,0.98,1.13),c.rgb,0.44)*shade;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
