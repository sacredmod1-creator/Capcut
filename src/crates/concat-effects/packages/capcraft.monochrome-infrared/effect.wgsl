struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=dot(c.rgb,vec3<f32>(.24,.86,-.1));let result=vec3<f32>(smoothstep(.04,.88,y));
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
