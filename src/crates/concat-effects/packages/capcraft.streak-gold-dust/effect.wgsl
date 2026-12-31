struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let q=vec2<f32>(uv.x*13.,uv.y*10.+t*1.5);let cell=floor(q);let a=rand(cell);let f=fract(q)-vec2<f32>(a,.5);let m=exp(-abs(f.x)*25.-abs(f.y)*5.)*step(.5,a);let result_rgb=c.rgb+vec3<f32>(1.,.62,.12)*m*d;
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
