struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let s=1.-smoothstep(.12,.68,y);let h=smoothstep(.4,.95,y);let result=c.rgb+vec3<f32>(-.09,.12,.08)*s+vec3<f32>(.12,-.05,.055)*h;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
