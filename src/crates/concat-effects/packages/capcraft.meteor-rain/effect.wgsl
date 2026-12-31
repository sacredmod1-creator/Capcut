struct Params {amount:f32,speed:f32,angle:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let t=frame.clip_time*(0.5+params.speed*0.045);let p=m*(uv-vec2<f32>(0.5))*vec2<f32>(5.0+params.density*0.12,3.0)+vec2<f32>(0.0,-t);
let id=floor(p);let r=vec2<f32>(hash(id,11.0),hash(id,42.0));let q=fract(p)-vec2<f32>(0.15+r.x*0.7,0.12+r.y*0.65);let tail=exp(-abs(q.x)*58.0)*exp(-abs(q.y)*8.0)*step(-0.35,q.y)*step(q.y,0.06);
return vec4<f32>(c.rgb+vec3<f32>(0.56,0.78,1.0)*tail*k*aa,c.a);
}
