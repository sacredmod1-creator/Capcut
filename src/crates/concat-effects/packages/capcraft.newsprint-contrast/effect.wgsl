struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let curve=y+0.21*(y-0.45)*exp(-pow((y-0.45)/0.6,2.0));
    let grade=max(curve,0.0)*vec3<f32>(1.06,1.01,0.91);
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
