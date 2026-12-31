struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=vec2<f32>(uv.x*15.+uv.y*3.,uv.y*7.+t*1.8);let f=fract(q)-.5;let h=hash21(floor(q));let m=exp(-abs(f.x)*43.-abs(f.y)*3.2)*step(.3,h);let s=sample(uv+vec2<f32>(.04*d*m,.018*d*m)).rgb;let result=s*vec3<f32>(.78,.91,1.)+vec3<f32>(.32,.63,.82)*m*d*.54;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
