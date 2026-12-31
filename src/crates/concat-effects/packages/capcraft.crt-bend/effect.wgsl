struct Params {amount:f32,speed:f32,depth:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let p=uv-vec2<f32>(0.5);let r=dot(p,p);let q=vec2<f32>(0.5)+p*(1.0+r*params.depth*0.008*k);let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let edge=max(abs(q.x-0.5),abs(q.y-0.5));let mask=1.0-smoothstep(0.47,0.52,edge);let t=frame.clip_time*(0.2+params.speed*0.018);let line=exp(-pow((uv.y-fract(t))/(0.015+params.width*0.0013),2.0));return vec4<f32>(mix(c.rgb,s.rgb*mask+line*0.09,k),c.a);
}
