struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=rotate21(p,t*.32)*vec2<f32>(8.,10.);let f=fract(q)-.5;let m=1.-smoothstep(.03,.1,min(abs(f.x),abs(f.y)));let h=hash21(floor(q));let v=rotate21(f,-t*.32)*d*.09;let result=sample(uv+v).rgb*(.89+.11*h)+vec3<f32>(.16,.24,.38)*m*d*.36;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
