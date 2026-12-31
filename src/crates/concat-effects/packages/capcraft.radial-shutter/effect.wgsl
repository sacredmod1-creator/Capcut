struct Params {amount:f32,speed:f32,blades:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.32+params.speed*0.025);let p=uv-vec2<f32>(0.5);let a=atan2(p.y,p.x)+t*1.5;let z=fract(a*params.blades/6.283);let pulse=0.4+0.3*sin(t);let mask=smoothstep(pulse-0.02,pulse+0.02,z);let s=sample(clamp(uv-p*(1.0-mask)*params.depth*0.008*k,vec2<f32>(0.0),vec2<f32>(1.0)));return vec4<f32>(mix(c.rgb,s.rgb*(0.4+0.6*mask),k*s.a),c.a);
}
