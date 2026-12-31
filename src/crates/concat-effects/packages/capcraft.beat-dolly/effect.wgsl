struct Params {amount:f32,bpm:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let a=params.angle*0.0174533;let center=vec2<f32>(0.5)+vec2<f32>(cos(a),sin(a))*0.23;let speed=pow(max(0.0,1.0-f),4.0);
let zoom=1.0+params.depth*0.011*k*speed;return sample(center+(uv-center)/zoom);
}
