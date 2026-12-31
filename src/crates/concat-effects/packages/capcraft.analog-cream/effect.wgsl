struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let sh=(1.0-smoothstep(0.01,0.45,y));
    let hi=smoothstep(0.25,0.95,y);
    let grade=c.rgb*(1.0-0.23*hi)+vec3<f32>(0.036,0.023,0.009)*sh+vec3<f32>(0.045,0.029,0.005)*hi;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
