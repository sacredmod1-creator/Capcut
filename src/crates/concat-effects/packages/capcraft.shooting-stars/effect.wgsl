struct Params {amount:f32,speed:f32,angle:f32,size:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let t=frame.clip_time*(0.25+params.speed*0.025);let p=m*(uv-vec2<f32>(0.5))*vec2<f32>(4.0,2.0)+vec2<f32>(-t,0.0);let id=floor(p);let r=vec2<f32>(hash(id,12.0),hash(id,31.0));let q=fract(p)-vec2<f32>(0.22+r.x*0.55,0.25+r.y*0.5);let w=0.015+params.size*0.0007;let d=exp(-abs(q.y)/w)*exp(-abs(q.x)*3.8)*step(-0.48,q.x)*step(q.x,0.025);let core=exp(-dot(q,q)/(w*w))*0.65;return vec4<f32>(c.rgb+vec3<f32>(0.65,0.86,0.98)*(d+core)*k*aa,c.a);
}
