struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.3+params.speed*0.025);let n=4.0+params.density*0.085;let grid=vec2<f32>(n,n*0.8);let p=uv*grid+vec2<f32>(0.0,-t*0.6);let id=floor(p);let r=vec2<f32>(hash(id,6.0),hash(id,18.0));let q=fract(p)-vec2<f32>(0.25)-r*0.5;let rad=0.026+params.size*0.0014;let d=abs(q)/rad;let shape=max(exp(-d.x*10.0-d.y*1.8),exp(-d.x*1.8-d.y*10.0));let twinkle=pow(max(0.0,sin(t*4.0+r.y*6.28)),2.0);return vec4<f32>(c.rgb+vec3<f32>(1.0,0.86,0.58)*shape*twinkle*k*aa,c.a);
}
