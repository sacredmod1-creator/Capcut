struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=3.0+params.density*0.055;let t=frame.clip_time*(0.22+params.speed*0.018);let p=uv*n+vec2<f32>(sin(uv.y*4.0+t)*0.25,-t);let id=floor(p);let r=vec2<f32>(hash(id,13.0),hash(id,21.0));let q=(fract(p)-vec2<f32>(0.25)-r*0.5)/(0.05+params.size*0.00175);let a=atan2(q.y,q.x)+t+r.x*6.28;let d=length(q);let edge=0.74+0.22*cos(a*5.0);let petal=1.0-smoothstep(edge-0.12,edge,d);let col=mix(vec3<f32>(0.84,0.15,0.35),vec3<f32>(1.0,0.76,0.85),smoothstep(0.10,0.72,d));return vec4<f32>(mix(c.rgb,col,petal*k*0.85*aa),c.a);
}
