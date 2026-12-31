struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=3.0+params.density*0.06;let t=frame.clip_time*(0.2+params.speed*0.02);let p=uv*n+vec2<f32>(sin(t+uv.y*3.0)*0.35,-t);let id=floor(p);let r=vec2<f32>(hash(id,33.0),hash(id,19.0));let q=(fract(p)-vec2<f32>(0.27)-r*0.46)/(0.07+params.size*0.0018);let a=sin(t+r.x*6.28)*1.0;let z=vec2<f32>(q.x*cos(a)-q.y*sin(a),q.x*sin(a)+q.y*cos(a));let shape=1.0-smoothstep(0.8,1.0,abs(z.x)*2.1+z.y*z.y*0.6);let vane=0.55+0.45*sin(z.y*18.0+abs(z.x)*12.0);return vec4<f32>(mix(c.rgb,vec3<f32>(0.94,0.88,0.77),shape*vane*k*0.68*aa),c.a);
}
