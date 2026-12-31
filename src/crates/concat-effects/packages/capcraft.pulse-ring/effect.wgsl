struct Params {amount:f32,bpm:f32,phase:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv); let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let dist=length(p); let dir=p/max(dist,0.0001);
    let t=fract(frame.clip_time*params.bpm/60.0+params.phase*0.01);
    let radius=0.035+0.72*t;
    let w=0.009+params.width*0.00035;
    let rad=(dist-radius)/w;
    let wave=exp(-rad*rad*0.50);
    let fade=1.0-t;
    let bend=sin(rad*1.7)*wave*k*0.024*fade;
    let hit=sample(clamp(uv+dir*vec2<f32>(1.0/aspect,1.0)*bend,vec2<f32>(0.0),vec2<f32>(1.0)));
    let glow=vec3<f32>(0.25,0.66,1.0)*wave*k*fade*0.52;
    return vec4<f32>(hit.rgb+glow*smoothstep(0.0,0.02,hit.a),hit.a);
}
