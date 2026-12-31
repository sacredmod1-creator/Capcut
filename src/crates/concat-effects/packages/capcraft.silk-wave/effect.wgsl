struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.027);let p=uv.y-0.5-0.2*sin(uv.x*8.0+t);let w=0.055+params.width*0.0024;let s=exp(-pow(p/w,2.0));let ridge=exp(-pow((p-w*0.4)/(w*0.17),2.0));
let ph=params.hue*0.0174533;let tint=vec3<f32>(0.55)+0.45*cos(vec3<f32>(ph,ph+2.09,ph+4.19));return vec4<f32>(c.rgb*(1.0-k*s*0.30)+tint*(s*0.42+ridge*0.24)*k*aa,c.a);
}
