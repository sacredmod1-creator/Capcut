struct Params {amount:f32,speed:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let p=m*(uv-vec2<f32>(0.5));let t=frame.clip_time*(0.3+params.speed*0.022);let bend=(0.35+0.25*sin(t))*params.depth*0.01*k;let x=clamp(p.x,-0.5,0.5);let qx=asin(clamp(x*1.65,-0.96,0.96))/1.65;let q=transpose(m)*vec2<f32>(mix(p.x,qx,bend),p.y)+vec2<f32>(0.5);let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let shade=1.0-bend*0.65*pow(abs(x)*2.0,2.0);return vec4<f32>(s.rgb*shade,s.a);
}
