struct Params {amount:f32,speed:f32,pleats:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.45+params.speed*0.028);let p=uv-vec2<f32>(0.5);let phase=p.x*params.pleats;let z=fract(phase);let id=floor(phase);let odd=select(-1.0,1.0,fract(id*0.5)>0.1);let amt=(0.2+0.2*sin(t))*params.depth*0.01*k;let x=p.x+(z-0.5)*odd*amt;let y=p.y/(1.0+amt*cos(z*6.283));let s=sample(clamp(vec2<f32>(0.5)+vec2<f32>(x,y),vec2<f32>(0.0),vec2<f32>(1.0)));let shade=1.0-amt*(0.6-0.6*cos(z*6.283));return vec4<f32>(s.rgb*shade,s.a);
}
