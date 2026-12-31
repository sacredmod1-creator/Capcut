struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=uv*vec2<f32>(2.,4.);let cell=floor(q);let f=fract(q)-.5;let h=hash21(cell);let q2=(cell+.5+f/(1.+d*.22*sin(t*2.+h*6.28)))/vec2<f32>(2.,4.);let line=smoothstep(.42,.48,max(abs(f.x),abs(f.y)));let tint=.5+.5*cos(vec3<f32>(0.,2.09,4.18)+h*6.28+t);let result=mix(sample(q2).rgb,tint,line*d*.7);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
