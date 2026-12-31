struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let f=sin(p.x*14.+sin(p.y*7.+t)*2.+t);let q=uv+vec2<f32>(f*d*.032,cos(p.y*12.-t)*d*.026);let s=sample(q).rgb;let col=mix(s,vec3<f32>(dot(s,vec3<f32>(.21,.72,.07))),.18);let result=floor(col*9.+.5)/9.+vec3<f32>(.025,.015,.035)*f;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
