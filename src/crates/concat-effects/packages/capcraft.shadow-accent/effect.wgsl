struct Params {amount:f32,bpm:f32,phase:f32,softness:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let beat=fract((frame.clip_time*params.bpm/60.0+params.phase*0.01)*0.5);
    let pulse=smoothstep(0.0,0.028,beat)*exp(-beat*10.0);
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let d=length((uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0));
    let inner=params.softness*0.004;
    let edge=smoothstep(inner,inner+0.41,d);
    let dim=1.0-k*pulse*(0.07+0.43*edge);
    return vec4<f32>(c.rgb*dim,c.a);
}
