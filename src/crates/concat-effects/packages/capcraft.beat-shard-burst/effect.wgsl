struct Params {amount:f32,bpm:f32,shards:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let pulse=exp(-f*5.0)*k;let p=uv-vec2<f32>(0.5);let a=atan2(p.y,p.x);let r=length(p);let sector=floor((a+3.14159)*params.shards/6.283);let phase=fract((a+3.14159)*params.shards/6.283);let dir=vec2<f32>(cos(sector*6.283/params.shards),sin(sector*6.283/params.shards));let q=clamp(uv+dir*hash(vec2<f32>(sector,3.0),4.0)*params.depth*0.0017*pulse,vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);let rim=exp(-min(phase,1.0-phase)*32.0)*smoothstep(0.05,0.3,r);return vec4<f32>(s.rgb+rim*pulse*0.19*aa,s.a);
}
