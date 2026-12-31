struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let x=uv.x*37.;let r=rand(vec2<f32>(floor(x),0));let f=abs(fract(x+sin(t*2.+r*3.)*(1.-uv.y)*2.)-.5);let blade=(1.-smoothstep(.05,.16,f))*smoothstep(.78-r*.22,.83-r*.22,uv.y);let result_rgb=mix(c.rgb,vec3<f32>(.035,.17,.06),blade*d);
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
