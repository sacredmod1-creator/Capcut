struct Params {amount:f32,speed:f32,angle:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let t=frame.clip_time*(0.4+params.speed*0.027);let d=dot(p,n)-0.22*sin(t);let seam=exp(-abs(d)*20.0);let q=clamp(uv+vec2<f32>(-n.y,n.x)*seam*sin(d*80.0)*params.depth*0.0018*k,vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);return vec4<f32>(s.rgb*(1.0-seam*k*0.28),s.a);
}
