struct Params {amount:f32,speed:f32,size:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.035);let p=(uv-vec2<f32>(0.5+cos(t)*0.12,0.5+sin(t)*0.12))*vec2<f32>(1.0,0.8);let r=length(p);let rad=0.14+params.size*0.0035;let w=0.006+params.width*0.0009;let d=(r-rad)/w;let g=exp(-d*d);let phase=atan2(p.y,p.x)*2.0+t+d*2.0;
let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(phase,phase+2.094,phase+4.189));return vec4<f32>(c.rgb+col*g*k*0.65*aa,c.a);
}
