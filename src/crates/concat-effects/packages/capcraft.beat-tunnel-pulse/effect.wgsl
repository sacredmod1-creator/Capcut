struct Params {amount:f32,bpm:f32,depth:f32,inset:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let amp=exp(-f*4.6)*k;let p=uv-vec2<f32>(0.5);let r=max(abs(p.x),abs(p.y));var rgb=c.rgb*(1.0-amp*0.42);
for(var i:i32=3;i>=1;i--){let z=f32(i);let rad=0.48/(1.0+z*params.inset*0.011*amp);let mask=1.0-smoothstep(rad-0.01,rad,r);let q=clamp(vec2<f32>(0.5)+p/(2.0*rad)+vec2<f32>(sin(f*5.0+z)*params.depth*0.0005*amp,0.0),vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);let edge=exp(-abs(r-rad)*110.0)*amp;rgb=mix(rgb,s.rgb,mask*s.a*amp)+edge*0.08;}return vec4<f32>(mix(c.rgb,rgb,k),c.a);
}
