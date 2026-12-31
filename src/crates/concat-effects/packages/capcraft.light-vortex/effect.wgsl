struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.35+params.speed*0.028);let p=uv-vec2<f32>(0.5);let r=length(p);let a=atan2(p.y,p.x);let s=sin(a*2.0-r*32.0+t*2.0);let w=0.05+params.width*0.003;let glow=exp(-pow(s/w,2.0))*smoothstep(0.02,0.18,r)*(1.0-smoothstep(0.48,0.72,r));let h=params.hue*0.0174533+a*0.65;let col=vec3<f32>(0.55)+0.45*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(c.rgb+col*glow*k*0.68*aa,c.a);
}
