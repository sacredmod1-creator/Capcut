struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*9.+vec2<f32>(t*.2,t*.5);let f=fract(q)-.5;let s=min(abs(f.x)+abs(f.y)*.3,abs(f.y)+abs(f.x)*.3);let m=exp(-s*25.)*(.5+.5*sin(t*2.+rand(floor(q))*6.28));let result_rgb=c.rgb+vec3<f32>(.8,.92,1.)*m*d;
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
