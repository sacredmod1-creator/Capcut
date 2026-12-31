struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let f=sin(uv.x*24.+sin(uv.y*6.+t)*2.+t*1.8);let q=uv+vec2<f32>(f*d*.045,0);let s=sample(q).rgb;let result=s*(.78+.22*f)+vec3<f32>(.15,.12,.24)*pow(max(f,0.),3.)*d;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
