struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let r=abs(p.x)+abs(p.y);let pulse=.5+.5*sin(t*3.);let w=.22+d*.23+(.15*pulse);let mask=1.-smoothstep(w-.02,w+.02,r);let inside=sample(p/(1.+d*.55*pulse)+.5).rgb;let outside=sample(p*(1.+d*.25)+.5).rgb*.75;let result=mix(outside,inside,mask)+vec3<f32>(.22,.30,.38)*exp(-abs(r-w)*68.)*d;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
