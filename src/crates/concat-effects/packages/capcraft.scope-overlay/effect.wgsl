struct Params {amount:f32,size:f32,speed:f32,tone:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let p=abs(uv-vec2<f32>(0.5));let inset=0.31+params.size*0.0011;let l=0.065;
let corner=max((1.0-smoothstep(0.002,0.005,abs(p.x-inset)))*smoothstep(inset-l,inset-l+0.01,p.y),(1.0-smoothstep(0.002,0.005,abs(p.y-inset)))*smoothstep(inset-l,inset-l+0.01,p.x));
let center=(1.0-smoothstep(0.002,0.004,min(p.x,p.y)))*(1.0-smoothstep(0.025,0.04,max(p.x,p.y)));
let t=fract(frame.clip_time*(0.15+params.speed*0.008));let meter=(1.0-smoothstep(0.006,0.01,abs(uv.y-0.88)))*step(0.2,uv.x)*step(uv.x,0.2+t*0.6);
return vec4<f32>(mix(c.rgb,vec3<f32>(0.65,0.86,0.73),min(1.0,corner+center+meter)*k*params.tone*0.01*aa),c.a);
}
