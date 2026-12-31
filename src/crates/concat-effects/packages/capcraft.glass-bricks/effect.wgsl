struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let row=floor(uv.y*7.);let cell=fract(vec2<f32>(uv.x*5.+fract(row*.5),uv.y*7.))-.5;let q=uv+cell*d*.13+vec2<f32>(sin(t*3.+row)*d*.025,0);let e=1.-smoothstep(.40,.49,max(abs(cell.x),abs(cell.y)));let result_rgb=sample(q).rgb*(.82+e*.25);
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
