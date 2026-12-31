struct Params {amount:f32,bpm:f32,depth:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let amp=exp(-f*4.0)*k;let p=uv-vec2<f32>(0.5);let d=0.04+params.depth*0.004;let s=sample(vec2<f32>(0.5)+p*(1.0+d*amp));let q=sample(vec2<f32>(0.5)+p*(1.0+d*amp*0.55));let e=length((s.rgb-q.rgb)*min(s.a,q.a));let a=params.hue*0.0174533;let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(a,a+2.094,a+4.189));return vec4<f32>(c.rgb+col*e*amp*0.85*aa,c.a);
}
