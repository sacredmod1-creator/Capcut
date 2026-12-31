struct Params {amount:f32,speed:f32,depth:f32,rows:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.028);let row=floor(uv.y*params.rows);let d=fract(uv.y*params.rows)-0.5;let wave=sin(t+row*1.2);let x=uv.x+(wave*d*d)*params.depth*0.0035*k;let q=sample(clamp(vec2<f32>(x,uv.y),vec2<f32>(0.0),vec2<f32>(1.0)));return vec4<f32>(q.rgb*(1.0-abs(d)*k*0.28),q.a);
}
