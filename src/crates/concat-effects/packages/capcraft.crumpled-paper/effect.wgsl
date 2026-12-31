struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.3+params.speed*0.024);let p=uv*(8.0+params.size*0.16);let n=sin(p.x+cos(p.y*1.7))+sin(p.y*1.2+sin(p.x*0.6));let ridge=exp(-abs(n)*7.0);let shade=sin(n*3.0+t)*ridge;return vec4<f32>(c.rgb*(1.0+shade*params.depth*0.005*k)+ridge*0.08*k*aa,c.a);
}
