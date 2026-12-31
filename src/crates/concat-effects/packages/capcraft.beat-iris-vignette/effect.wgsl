struct Params {amount:f32,bpm:f32,size:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let pulse=exp(-f*5.0);let r=length((uv-vec2<f32>(0.5))*vec2<f32>(1.0,0.82));let cut=0.58-params.size*0.003*pulse;let w=0.02+params.width*0.0015;let g=smoothstep(cut-w,cut+w,r);return vec4<f32>(c.rgb*(1.0-g*k*pulse*0.76),c.a);
}
