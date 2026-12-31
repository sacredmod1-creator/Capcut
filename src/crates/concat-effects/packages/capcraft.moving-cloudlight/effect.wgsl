struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.18+params.speed*0.018);let p=uv*(3.0+params.size*0.12)+vec2<f32>(t,t*0.3);let n=sin(p.x+sin(p.y*1.6))+cos(p.y*1.4+sin(p.x*0.72));let cloud=smoothstep(-0.3,0.7,n);let edge=exp(-pow((n-0.5)/0.25,2.0));return vec4<f32>(c.rgb*(1.0-cloud*params.depth*0.006*k)+vec3<f32>(0.31,0.18,0.065)*edge*k*aa,c.a);
}
