struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let center=vec2<f32>(.5+.13*sin(t),.5+.11*cos(t));let v=uv-center;let r=length(v);let a=atan2(v.y,v.x);let m=exp(-pow((r-(.27+.06*sin(t*1.8)))/.035,2.));let tint=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+a+t*1.2);let result=c.rgb+tint*m*d*.6;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
