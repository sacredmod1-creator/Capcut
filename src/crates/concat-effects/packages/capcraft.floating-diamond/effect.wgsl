struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.36+params.speed*0.028);let p=uv-vec2<f32>(0.5);let a=t*0.62;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let q=m*p;let r=0.18+params.size*0.0034;let d=abs(q.x)+abs(q.y);let mask=1.0-smoothstep(r-0.008,r,d);let s=sample(clamp(q/r*0.55+vec2<f32>(0.5),vec2<f32>(0.0),vec2<f32>(1.0)));let ph=params.hue*0.0174533;let tint=vec3<f32>(0.55)+0.45*cos(vec3<f32>(ph,ph+2.094,ph+4.189));let bg=c.rgb*0.38+tint*0.15;return vec4<f32>(mix(c.rgb,mix(bg,s.rgb,mask*s.a),k),c.a);
}
