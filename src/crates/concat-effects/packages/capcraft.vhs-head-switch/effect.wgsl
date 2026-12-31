struct Params {amount:f32,speed:f32,depth:f32}
fn hash15(v:vec2<f32>)->f32{return fract(sin(dot(v,vec2<f32>(127.1,311.7)))*43758.5453);}
fn rot15(v:vec2<f32>,a:f32)->vec2<f32>{return vec2<f32>(v.x*cos(a)-v.y*sin(a),v.x*sin(a)+v.y*cos(a));}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let t=frame.clip_time*params.speed*.01;let d=params.depth*.01;let p=uv-.5;
let seam=.72+.18*sin(t*1.8);let band=exp(-abs(uv.y-seam)*28.);let shift=vec2<f32>(d*.11*band*sin(uv.y*90.+t*3.),0);let base=sample(uv+shift).rgb;let chroma=sample(uv+shift+vec2<f32>(d*.025,0)).rgb;let result=vec3<f32>(base.r,chroma.g,chroma.b)*(.91+.09*sin(uv.y*195.))+vec3<f32>(hash15(floor(uv*130.)+floor(t*8.))*.11*band);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k*(.6+.4*d)),c.a);}
