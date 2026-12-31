struct Params {amount:f32,speed:f32,depth:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.3+params.speed*0.024);let horizon=0.45+0.12*sin(t);let y=max(0.0,uv.y-horizon);let amp=params.depth*0.01*k;let perspective=1.0+y*3.0*amp;let q=vec2<f32>(0.5+(uv.x-0.5)/perspective,clamp(horizon-y*perspective,0.0,1.0));let s=sample(q);let mask=smoothstep(0.0,0.01+params.width*0.001,y);return vec4<f32>(mix(c.rgb,s.rgb*(1.0-y*0.8),mask*k*s.a),c.a);
}
