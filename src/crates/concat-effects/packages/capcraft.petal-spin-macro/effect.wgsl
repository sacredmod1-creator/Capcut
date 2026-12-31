struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*vec2<f32>(5.,7.)+vec2<f32>(sin(t)*.3,t*.34);let cell=floor(q);let h=hash21(cell);let f=rotate21(fract(q)-.5,t*.6+6.28*h);let r=length(f*vec2<f32>(1.8,1.));let vein=exp(-abs(f.x)*26.);let m=(1.-smoothstep(.15,.25,r))*step(.34,h);let col=mix(vec3<f32>(.9,.20,.4),vec3<f32>(1.,.8,.87),vein*.42);let result=mix(c.rgb,col,m*d);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
