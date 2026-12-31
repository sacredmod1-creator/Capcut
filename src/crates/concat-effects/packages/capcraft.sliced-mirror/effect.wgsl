struct Params {amount:f32,speed:f32,angle:f32,strips:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let d=dot(p,n);let g=d*params.strips;let tile=floor(g);let phase=fract(g)-0.5;let t=frame.clip_time*(0.5+params.speed*0.035);
let mirror=select(-1.0,1.0,fract(tile*0.5)>0.1);let q=uv+n*(phase*(mirror-1.0)/params.strips+sin(t+tile)*0.045)*k;let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));return vec4<f32>(s.rgb,s.a);
}
