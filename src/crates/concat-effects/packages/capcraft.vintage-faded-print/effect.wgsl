struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let result=mix(c.rgb,vec3<f32>(y),.26)*vec3<f32>(1.04,1.,.82)*.82+vec3<f32>(.12,.095,.075);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
