struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let n=vec2<f32>(17.,23.)/(.5+d);let r=(floor(uv*n)+.5)/n;let q=sample(r).rgb;let edge=fract(uv*n);let grid=smoothstep(.02,.12,min(edge.x,edge.y));let f=.7+.3*sin(t*1.6);let result=q*(.88+.12*grid*f);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
