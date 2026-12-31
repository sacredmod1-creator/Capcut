struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let col=floor(uv.x*8.);let h=hash21(vec2<f32>(col,floor(t*2.)));let r=step(.48,h);let q=vec2<f32>(uv.x,fract(mix(uv.y,1.-uv.y,r)+(h-.5)*d*.65+1.));let result=sample(q).rgb*(.72+.28*h);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
