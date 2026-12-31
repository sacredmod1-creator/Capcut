struct Params {amount:f32,bpm:f32,phase:f32,twist:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let clock=frame.clip_time*params.bpm/60.0+params.phase*0.01;
    let t=fract(clock);
    let polarity=select(1.0,-1.0,fract(floor(clock)*0.5)>0.25);
    let a=polarity*k*params.twist*0.0174532925*exp(-t*5.7)*cos(16.0*t);
    let s=sin(a);let co=cos(a);
    // Largest half-extent of the rotated aspect-aware rectangle.
    let z=max(abs(co)+abs(s)*aspect,abs(co)+abs(s)/aspect);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0)/max(z,1.0);
    let q=vec2<f32>(co*p.x+s*p.y,-s*p.x+co*p.y);
    let src=q*vec2<f32>(1.0/aspect,1.0)+vec2<f32>(0.5);
    return sample(clamp(src,vec2<f32>(0.0),vec2<f32>(1.0)));
}
