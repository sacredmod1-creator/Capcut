struct Params {amount:f32,bpm:f32,width:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let x=dot(uv-vec2<f32>(0.5),n);let center=(f-0.28)*1.35;let w=0.015+params.width*0.0025;let d=(x-center)/w;let veil=exp(-pow(d,2.0))*exp(-f*2.8);let edge=exp(-pow((d-0.76)*6.0,2.0));return vec4<f32>(c.rgb+vec3<f32>(0.95,0.56,0.13)*(veil+edge*0.33)*k*aa,c.a);
}
