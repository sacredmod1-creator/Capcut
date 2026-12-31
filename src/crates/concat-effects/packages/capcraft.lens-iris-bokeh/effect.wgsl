struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=vec2<f32>(uv.x*5.+sin(t*.7)*.4,uv.y*6.+t*.34);let f=fract(q)-.5;let h=hash21(floor(q));let a=atan2(f.y,f.x);let sides=cos(floor(a/1.0472+.5)*1.0472-a);let r=length(f)*sides;let m=1.-smoothstep(.10+.09*h,.18+.1*h,r);let tint=mix(vec3<f32>(.85,.38,.2),vec3<f32>(.42,.69,1.),h);let result=c.rgb+tint*m*d*.27;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
