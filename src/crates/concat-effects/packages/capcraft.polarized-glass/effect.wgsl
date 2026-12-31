struct Params {amount:f32,speed:f32,angle:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.022);let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let d=dot(uv-vec2<f32>(0.5),dir);let wave=0.5+0.5*sin(d*12.0+t);let ph=params.hue*0.0174533+wave*4.0;let col=vec3<f32>(0.55)+0.45*cos(vec3<f32>(ph,ph+2.094,ph+4.189));return vec4<f32>(mix(c.rgb,c.rgb*(0.48+wave*0.6)+col*0.3,k*aa),c.a);
}
