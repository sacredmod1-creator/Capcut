struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*10.+vec2<f32>(t*.2,t*1.4);let a=rand(floor(q));let f=rot(fract(q)-.5,t*2.+a*6.28);let m=1.-smoothstep(.09,.13,max(abs(f.x),abs(f.y)*.5));let result_rgb=c.rgb+(.5+.5*cos(vec3<f32>(0.,2.1,4.2)+a*6.28))*m*d;
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
