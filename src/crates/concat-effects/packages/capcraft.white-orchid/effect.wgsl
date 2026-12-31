struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let w=smoothstep(0.06,0.55,y);
    let grade=mix(vec3<f32>(y),c.rgb,0.68)+vec3<f32>(0.09,0.035,0.07)*w*(1.0-smoothstep(0.75,1.2,y));
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
