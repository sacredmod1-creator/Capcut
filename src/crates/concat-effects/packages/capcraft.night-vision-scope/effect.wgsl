struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(3.0+params.speed*0.13);let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let gran=hash(floor(uv*frame.size/(1.0+params.size*0.06)),floor(t))-0.5;let edge=1.0-smoothstep(0.3,0.72,length(uv-vec2<f32>(0.5)));let v=pow(max(0.0,l),0.6)+gran*params.depth*0.0022;return vec4<f32>(mix(c.rgb,vec3<f32>(0.17,0.86,0.32)*v*edge,k*aa),c.a);
}
