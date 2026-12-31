struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let l=1.-smoothstep(.18,.72,y);let result=c.rgb*vec3<f32>(.83,.94,1.17)+vec3<f32>(-.045,.01,.065)*l;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
