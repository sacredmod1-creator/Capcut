struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=4.0+params.density*0.075;let t=frame.clip_time*(0.25+params.speed*0.025);let p=uv*n+vec2<f32>(sin(t)*0.2,-t);let cell=floor(p);let r=vec2<f32>(hash(cell,11.0),hash(cell,22.0));let q=(fract(p)-vec2<f32>(0.2)-r*0.6)/(0.06+params.size*0.0018);let a=t*2.0+r.x*6.283;let z=vec2<f32>(q.x*cos(a)-q.y*sin(a),q.x*sin(a)+q.y*cos(a));let diamond=1.0-smoothstep(0.85,1.0,abs(z.x)+abs(z.y));let tint=vec3<f32>(0.55)+0.45*cos(vec3<f32>(r.y*6.28,r.y*6.28+2.094,r.y*6.28+4.189));return vec4<f32>(mix(c.rgb,tint*(0.6+0.4*abs(cos(a))),diamond*k*aa),c.a);
}
