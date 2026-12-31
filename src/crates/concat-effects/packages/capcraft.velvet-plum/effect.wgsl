struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let m=exp(-pow(abs((y-0.29)/0.34),2.0));
    let grade=mix(vec3<f32>(y),c.rgb,0.76)+vec3<f32>(0.05,-0.012,0.071)*m;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
