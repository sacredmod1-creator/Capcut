struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let w=smoothstep(0.03,0.35,y)*(1.0-smoothstep(0.65,1.15,y));
    let grade=c.rgb*vec3<f32>(1.0+0.22*w,1.0+0.04*w,1.0-0.18*w)+vec3<f32>(0.0,0.006,0.017)*(1.0-smoothstep(0.03,0.25,y));
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
