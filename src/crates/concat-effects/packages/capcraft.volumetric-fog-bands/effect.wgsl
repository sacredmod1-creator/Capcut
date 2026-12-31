struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.021);var sum=0.0;let w=0.055+params.width*0.0022;
for(var i:i32=0;i<3;i++){let z=f32(i);let y=0.18+z*0.30+sin(uv.x*(5.0+z*2.0)+t*(0.8+z*0.3))*0.10;let n=sin(uv.x*13.0-z*2.0+t)*0.25+0.75;sum+=exp(-pow((uv.y-y)/w,2.0))*n/(1.0+z*0.5);}
let h=params.hue*0.0174533;let col=vec3<f32>(0.75)+0.25*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(mix(c.rgb,col,min(sum*0.42,0.75)*k*aa),c.a);
}
