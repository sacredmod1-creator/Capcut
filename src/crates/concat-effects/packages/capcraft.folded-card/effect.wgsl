struct Params {amount:f32,speed:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let d=dot(p,n);let t=frame.clip_time*(0.6+params.speed*0.022);let bend=sin(t)*k*params.depth*0.005;let fold=1.0-abs(d)*bend*2.0;
let q=uv+n*d*(1.0/max(fold,0.4)-1.0);let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let shade=1.0-abs(bend)*smoothstep(-0.05,0.08,d)*0.42;
return vec4<f32>(s.rgb*shade,s.a);
}
