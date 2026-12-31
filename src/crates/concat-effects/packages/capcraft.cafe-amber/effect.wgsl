struct Params { amount: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let y=luma(c.rgb);
    let blue=max(c.b-max(c.r,c.g),0.0);
    let shade=1.0-smoothstep(0.03,0.6,y);
    let grade=c.rgb+vec3<f32>(0.08,0.032,-0.025)*shade+vec3<f32>(0.02,0.03,-0.28)*blue;
    
    return vec4<f32>(mix(c.rgb,grade,params.amount*0.01),c.a);
}
