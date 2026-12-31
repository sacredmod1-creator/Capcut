struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let s=exp(-pow((y-0.24)/0.31,2.0));
    let grade=c.rgb+vec3<f32>(0.09,0.071,0.045)*s;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
