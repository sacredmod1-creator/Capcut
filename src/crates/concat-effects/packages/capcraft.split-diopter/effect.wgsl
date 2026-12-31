struct Params {amount:f32,size:f32,angle:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let d=min(length(p-dir*0.24),length(p+dir*0.24));let r=0.05+params.size*0.002;let mask=smoothstep(r,r+0.09,d)*k;let rad=params.depth*0.00025;var rgb=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<6;i++){let b=f32(i)*1.047198;let s=sample(uv+vec2<f32>(cos(b),sin(b))*rad*mask);rgb+=s.rgb*s.a;w+=s.a;}return vec4<f32>(mix(c.rgb,rgb/max(w,0.001),mask),c.a);
}
