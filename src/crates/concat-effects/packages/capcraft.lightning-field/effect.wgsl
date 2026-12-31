struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.03);let x=uv.x;let row=floor(x*17.0);let seed=hash(vec2<f32>(row,3.0),floor(t*2.0));let next=hash(vec2<f32>(row+1.0,3.0),floor(t*2.0));let y=0.5+0.17*sin(x*8.0+t)+mix(seed,next,fract(x*17.0))*0.16;let w=0.003+params.width*0.00024;let d=abs(uv.y-y);let bolt=exp(-d/w)+0.26*exp(-d/(w*5.0));let branch=exp(-abs(uv.y-y-(x-0.5)*sin(t)*0.24)/w)*0.35;let h=params.hue*0.0174533;let col=vec3<f32>(0.65)+0.35*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(c.rgb+col*(bolt+branch)*k*aa,c.a);
}
