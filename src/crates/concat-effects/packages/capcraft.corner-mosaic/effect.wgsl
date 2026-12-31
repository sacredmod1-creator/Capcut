struct Params {amount:f32,speed:f32,width:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.5+params.speed*0.025);let p=uv-vec2<f32>(0.5);let id=sign(p);let o=id*(0.12+params.depth*0.0017)*sin(t+id.x*id.y);let gap=0.005+params.width*0.0007;let line=smoothstep(gap,gap+0.012,min(abs(p.x),abs(p.y)));let q=clamp(uv+o*k,vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);return vec4<f32>(mix(c.rgb,s.rgb*line,k*s.a),c.a);
}
