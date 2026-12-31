struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let curve=y+(0.12*(y-0.35))*exp(-pow((y-0.45)/0.55,2.0));
    let grade=curve*vec3<f32>(0.94,1.0,1.07)+vec3<f32>(0.006,0.009,0.012)*(1.0-smoothstep(0.0,0.25,y));
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
