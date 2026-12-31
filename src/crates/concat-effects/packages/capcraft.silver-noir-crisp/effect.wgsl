struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=dot(c.rgb,vec3<f32>(.32,.57,.11));let v=smoothstep(.06,.84,y);let result=vec3<f32>(v*.91+.035);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
