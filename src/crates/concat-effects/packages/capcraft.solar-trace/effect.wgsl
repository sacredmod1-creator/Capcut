struct Params {amount:f32,speed:f32,threshold:f32,curve:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.5+params.speed*0.028);let edge=0.12+params.threshold*0.007+0.12*sin(t);
let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let band=0.018+params.curve*0.0014;let gate=smoothstep(edge-band,edge+band,l);
return vec4<f32>(mix(c.rgb,mix(c.rgb,vec3<f32>(1.0)-c.rgb,gate),k*aa),c.a);
}
