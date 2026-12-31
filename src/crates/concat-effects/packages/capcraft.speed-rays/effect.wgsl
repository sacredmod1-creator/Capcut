struct Params { amount:f32, bpm:f32, phase:f32, density:f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let d=length(p);
    let a=atan2(p.y,p.x)/6.2831853+0.5;
    let t=frame.clip_time*params.bpm/60.0+params.phase*0.01;
    let cycle=fract(t);
    let count=round(24.0+params.density*0.70);
    let sector=floor(a*count);
    let edge=abs(fract(a*count)-0.5);
    let rand=hash(vec2<f32>(sector,0.0),51.0);
    let inner=0.20+0.23*rand;
    let ray=(1.0-smoothstep(0.045,0.16,edge))*smoothstep(inner,inner+0.14,d);
    let sweep=0.64+0.36*sin(14.0*d-10.0*cycle+rand*4.0);
    let impulse=0.36+0.64*exp(-cycle*5.2);
    let lit=ray*sweep*impulse*k*0.68;
    let shade=1.0-0.10*k*smoothstep(0.36,0.70,d);
    return vec4<f32>(c.rgb*shade+vec3<f32>(0.72,0.90,1.0)*lit*smoothstep(0.0,0.02,c.a),c.a);
}
