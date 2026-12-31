struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let l=dot(c.rgb,vec3<f32>(.21,.72,.07));let f=sin((uv.x+uv.y)*140.+t*3.);let g=sin((uv.x-uv.y)*95.-t*2.);let ink=smoothstep(l-.6,l-.2,f)*smoothstep(l-.8,l-.25,g);let result_rgb=mix(vec3<f32>(.07,.08,.12),c.rgb*.8+.15,ink);
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
