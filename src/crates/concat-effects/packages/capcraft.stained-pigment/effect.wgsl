struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.15+params.speed*0.018);let p=uv*(5.0+params.size*0.12);let n=sin(p.x+sin(p.y*1.2+t))+cos(p.y*1.6+sin(p.x*0.7-t));let d=smoothstep(-0.25,0.85,n);let edge=exp(-pow((n-0.2)/0.23,2.0));let phase=params.hue*0.0174533;let tint=vec3<f32>(0.45)+0.45*cos(vec3<f32>(phase,phase+2.094,phase+4.189));return vec4<f32>(mix(c.rgb,c.rgb*(0.58+0.32*d)+tint*(0.28+0.24*edge),k*aa),c.a);
}
