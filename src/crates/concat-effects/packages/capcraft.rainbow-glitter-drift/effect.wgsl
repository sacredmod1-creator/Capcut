struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*vec2<f32>(12.,16.)+vec2<f32>(sin(t)*.38,t*.66);let cell=floor(q);let h=hash21(cell);let f=fract(q)-.5;let a=exp(-min(abs(f.x)+abs(f.y)*.18,abs(f.y)+abs(f.x)*.18)*33.);let tint=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+h*6.28+t);let result=c.rgb+tint*a*d*step(.38,h);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
