struct Params {amount:f32,bpm:f32,phase:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let t=fract((frame.clip_time*params.bpm/60.0+params.phase*0.01)*0.5);
    let pulse=exp(-t*9.0)*smoothstep(0.0,0.06,t);
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let origin=vec2<f32>(0.5)+vec2<f32>(cos(a),sin(a))*0.47;
    let d=(uv-origin)*vec2<f32>(aspect,1.0);
    let area=exp(-dot(d,d)*12.0);
    let tint=mix(vec3<f32>(1.0,0.48,0.15),vec3<f32>(0.35,0.69,1.0),0.5+0.5*cos(a));
    // Filmic soft additive light: local and limited rather than a hard flash.
    let light=tint*k*pulse*area*0.86*smoothstep(0.0,0.02,c.a);
    return vec4<f32>(c.rgb+light,c.a);
}
