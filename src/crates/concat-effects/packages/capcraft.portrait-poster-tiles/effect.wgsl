struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*vec2<f32>(3.,3.);let h=hash21(floor(q));let f=fract(q);let v=vec2<f32>(sin(t*2.+h*6.28),cos(t*1.5+h*6.28))*d*.07;let z=sample(uv+v).rgb;let border=smoothstep(.04,.09,min(min(f.x,f.y),min(1.-f.x,1.-f.y)));let result=mix(vec3<f32>(.05,.08,.13),z,border);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
