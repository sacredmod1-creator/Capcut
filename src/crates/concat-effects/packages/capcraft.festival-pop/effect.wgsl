struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let chroma=max(c.r,max(c.g,c.b))-min(c.r,min(c.g,c.b));
    let v=1.0+0.65*(1.0-smoothstep(0.0,0.85,chroma));
    let grade=vec3<f32>(y)+(c.rgb-vec3<f32>(y))*v+vec3<f32>(0.027)*exp(-pow((y-0.4)/0.35,2.0));
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
