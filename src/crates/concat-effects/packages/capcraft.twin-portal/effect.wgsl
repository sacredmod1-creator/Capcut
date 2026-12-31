struct Params {amount:f32,speed:f32,depth:f32}
fn rand(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let z1=vec2<f32>(.28,.4+sin(t*2.)*.1);let z2=vec2<f32>(.73,.6-sin(t*2.)*.1);let r=.21+d*.12;let a=1.-smoothstep(r-.01,r,length(uv-z1));let b=1.-smoothstep(r-.01,r,length(uv-z2));let result_rgb=mix(c.rgb*.42,sample((uv-z1)*1.6+.5).rgb,a)* (1.-b)+sample((uv-z2)*1.6+.5).rgb*b;
return vec4<f32>(mix(c.rgb,clamp(result_rgb,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);
}
