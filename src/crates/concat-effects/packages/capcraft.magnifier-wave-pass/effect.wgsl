struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let cen=vec2<f32>(.5+.27*sin(t*1.4),.5+.24*cos(t*1.2));let v=uv-cen;let r=length(v);let radius=.18+.12*d;let ease=1.-smoothstep(radius-.06,radius+.02,r);let q=cen+v/(1.+d*ease*.62);let result=sample(q).rgb+vec3<f32>(.1,.2,.3)*exp(-abs(r-radius)*65.)*d;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
