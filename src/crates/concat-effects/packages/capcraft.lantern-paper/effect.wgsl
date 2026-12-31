struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.35+params.speed*0.025);let p=uv*(5.0+params.size*0.13);let x=fract(p.x);let y=fract(p.y);let cell=1.0-exp(-min(min(x,1.0-x),min(y,1.0-y))*12.0);let shine=(0.6+0.4*sin(t+floor(p.x)*0.7+floor(p.y)*0.42));let a=params.hue*0.0174533;let tint=vec3<f32>(0.5)+0.5*cos(vec3<f32>(a,a+2.094,a+4.189));return vec4<f32>(c.rgb*(1.0-k*(1.0-cell)*0.22)+tint*cell*shine*k*0.36*aa,c.a);
}
