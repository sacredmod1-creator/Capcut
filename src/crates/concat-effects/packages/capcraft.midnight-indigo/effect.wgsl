struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let m=exp(-pow((y-0.26)/0.29,2.0));
    let grade=c.rgb*vec3<f32>(1.0-0.28*m,1.0-0.19*m,1.0+0.32*m);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
