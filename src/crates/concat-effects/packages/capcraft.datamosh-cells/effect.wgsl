struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=floor(frame.clip_time*(2.0+params.speed*0.14));let grid=5.0+(100.0-params.size)*0.16;let id=floor(uv*grid);let r=hash(id,t+3.0);
let gate=smoothstep(0.52,0.85,r);let d=vec2<f32>(hash(id,t+5.0)-0.5,hash(id,t+7.0)-0.5)*params.depth*0.003*k*gate;
let s=sample(clamp(uv+d,vec2<f32>(0.0),vec2<f32>(1.0)));let q=floor(s.rgb*12.0+0.5)/12.0;
return vec4<f32>(mix(s.rgb,q,gate*k),s.a);
}
