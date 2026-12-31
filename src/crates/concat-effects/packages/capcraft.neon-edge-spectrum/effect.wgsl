struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let e=vec2<f32>(.003+.015*d,.0);let dx=length(sample(uv+e).rgb-sample(uv-e).rgb);let dy=length(sample(uv+e.yx).rgb-sample(uv-e.yx).rgb);let gate=smoothstep(.04,.38,dx+dy);let tint=.5+.5*cos(vec3<f32>(0.,2.094,4.188)+uv.y*7.+t*2.);let result=c.rgb*.43+tint*gate*d*.95;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
