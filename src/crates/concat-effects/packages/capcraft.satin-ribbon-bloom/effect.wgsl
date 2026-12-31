struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let a=abs(p.y-sin(p.x*8.+t*1.8)*.22);let b=abs(p.y-cos(p.x*4.7-t*1.4)*.29);let w=.035+.035*d;let m=exp(-pow(a/w,2.));let n=exp(-pow(b/w,2.));let result=c.rgb+vec3<f32>(.78,.48,.6)*m*d*.43+vec3<f32>(.28,.52,.83)*n*d*.36;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
