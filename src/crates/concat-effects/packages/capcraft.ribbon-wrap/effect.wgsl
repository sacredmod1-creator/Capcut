struct Params {amount:f32,speed:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let p=m*(uv-vec2<f32>(0.5));let t=frame.clip_time*(0.35+params.speed*0.024);let bend=sin(p.y*8.0+t)*params.depth*0.003*k;let scale=1.0+0.28*cos(p.y*8.0+t)*params.depth*0.01*k;let q=clamp(transpose(m)*vec2<f32>((p.x+bend)/scale,p.y)+vec2<f32>(0.5),vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);return vec4<f32>(s.rgb*(1.0-abs(bend)*0.42),s.a);
}
