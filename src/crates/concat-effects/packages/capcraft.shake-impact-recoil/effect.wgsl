struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let f=fract(t*.73);let g=exp(-f*7.);let a=sin(f*19.)*g*d*.17;let v=vec2<f32>(sin(f*22.),cos(f*17.))*g*d*.07;let result=sample(rot15(p,a)/(1.+g*d*.3)+.5+v).rgb;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
