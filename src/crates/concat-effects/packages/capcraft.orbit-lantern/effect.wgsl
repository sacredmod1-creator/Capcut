struct Params {amount:f32,speed:f32,size:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.029)+params.angle*0.0174533;let p=uv-vec2<f32>(0.5+0.4*cos(t),0.5+0.4*sin(t));let r=0.08+params.size*0.004;
let fall=exp(-dot(p,p)/(r*r));return vec4<f32>(c.rgb+vec3<f32>(0.65,0.29,0.063)*fall*k*aa,c.a);
}
