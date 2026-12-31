struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.35+params.speed*0.032);let r=6.0+(100.0-params.size)*0.18;let p=uv*r;let w=sin(p.x*1.3+t+sin(p.y+t))+sin(p.y*1.2-t*0.7+cos(p.x*0.8));let line=exp(-abs(w)*9.0);
let ph=params.hue*0.0174533;let col=vec3<f32>(0.6)+0.4*cos(vec3<f32>(ph,ph+2.094,ph+4.189));return vec4<f32>(c.rgb+col*line*k*0.38*aa,c.a);
}
