struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let sh=(1.0-smoothstep(0.02,0.5,y))*clamp(y*4.0,0.0,1.0);
    let hi=smoothstep(0.15,0.95,y);
    let grade=c.rgb+vec3<f32>(-0.02,0.036,0.043)*sh+vec3<f32>(0.09,0.008,-0.02)*hi;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
