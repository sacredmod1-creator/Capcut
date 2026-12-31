struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.025);let line=0.24+0.13*sin(uv.x*9.0+t)+0.06*cos(uv.x*19.0-t);let d=(uv.y-line)/(0.04+params.width*0.002);let curtain=exp(-abs(d)*2.2)*(0.48+0.52*pow(abs(sin(uv.x*46.0+t)),2.0));let ph=params.hue*0.0174533+uv.x*2.0;let col=vec3<f32>(0.5)+0.5*cos(vec3<f32>(ph,ph+2.094,ph+4.189));return vec4<f32>(c.rgb+col*curtain*k*0.62*aa,c.a);
}
