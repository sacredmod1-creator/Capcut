struct Params {amount:f32,bpm:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let g=sin(f*6.283)*exp(-f*4.0)*params.depth*0.007*k;let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let p=m*(uv-vec2<f32>(0.5));let warped=p*vec2<f32>(1.0-g*0.6,1.0+g*0.25);return sample(clamp(transpose(m)*warped+vec2<f32>(0.5),vec2<f32>(0.0),vec2<f32>(1.0)));
}
