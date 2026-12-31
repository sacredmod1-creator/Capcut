struct Params {amount:f32,speed:f32,depth:f32,size:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.8+params.speed*0.032);let stride=1.0+params.size*0.07;let y=floor(uv.y*frame.size.y/stride);let odd=select(-1.0,1.0,fract(y*0.5)>0.1);let amt=sin(t*3.1+y*0.07)*odd*params.depth*0.0009*k;let s=sample(clamp(uv+vec2<f32>(amt,0.0),vec2<f32>(0.0),vec2<f32>(1.0)));return vec4<f32>(s.rgb*(1.0-k*0.12*max(0.0,odd)),s.a);
}
