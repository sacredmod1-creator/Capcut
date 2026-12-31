struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let m=exp(-pow(abs((y-0.41)/0.22),2.0));
    let grade=(y+0.09*m)*vec3<f32>(0.96,1.02,1.11);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
