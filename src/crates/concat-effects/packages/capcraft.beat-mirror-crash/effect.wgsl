struct Params {amount:f32,bpm:f32,depth:f32,bands:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let amp=exp(-f*6.0)*k;let p=uv-vec2<f32>(0.5);let b=floor(uv.y*params.bands);let y=fract(uv.y*params.bands);let m=select(0.0,1.0,fract(b*0.5)>0.1);let q=vec2<f32>(mix(uv.x,1.0-uv.x,m*amp),clamp(uv.y+(y-0.5)*params.depth*0.0011*amp,0.0,1.0));let s=sample(q);let line=exp(-min(y,1.0-y)*55.0)*amp;return vec4<f32>(mix(c.rgb,s.rgb,amp*s.a)+line*0.2*aa,c.a);
}
