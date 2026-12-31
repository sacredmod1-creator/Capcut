struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let v=vec2<f32>(sin(t*1.9),cos(t*2.1))*d*.10;let q=p/(1.+d*.22)+.5+v;let a=sample(q).rgb;let sh=sample(q-v*2.).rgb;let dist=max(abs(q.x-.5),abs(q.y-.5));let m=1.-smoothstep(.40,.46,dist);let result=mix(sh*.38,a,m)+vec3<f32>(.15,.16,.30)*exp(-abs(dist-.44)*55.)*d;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
