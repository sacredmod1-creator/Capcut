struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let sh=1.-smoothstep(.06,.54,y);let hi=smoothstep(.35,.9,y);let result=c.rgb+vec3<f32>(-.08,.065,.078)*sh+vec3<f32>(.12,.035,-.065)*hi;
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
