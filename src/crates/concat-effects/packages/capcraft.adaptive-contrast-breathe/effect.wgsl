struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let e=vec2<f32>(.012+d*.035,0);let base=(sample(uv+e).rgb+sample(uv-e).rgb+sample(uv+e.yx).rgb+sample(uv-e.yx).rgb)*.25;let m=.75+.25*sin(t*1.7);let l=dot(c.rgb,vec3<f32>(.2126,.7152,.0722));let lift=(1.-l)*l*.32;let result=c.rgb+(c.rgb-base)*(.35+d*m)+vec3<f32>(lift*d);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
