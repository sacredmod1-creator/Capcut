struct Params {amount:f32,speed:f32,depth:f32}
fn hash21(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rotate21(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let beamA=abs(p.x-(.18*sin(t*1.7)+p.y*.45));let beamB=abs(p.x-(.18*cos(t*1.3)-p.y*.55));let a=exp(-pow(beamA/(.09+.05*d),2.));let b=exp(-pow(beamB/(.09+.05*d),2.));let result=c.rgb*(.69+.31*max(a,b))+vec3<f32>(.35,.16,.72)*a*d*.6+vec3<f32>(.09,.6,.8)*b*d*.44;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
