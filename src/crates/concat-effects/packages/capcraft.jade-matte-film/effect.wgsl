struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let sh=1.-smoothstep(.03,.6,y);let result=mix(c.rgb,vec3<f32>(y),.15)*.88+.08+vec3<f32>(-.03,.06,.025)*sh;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
