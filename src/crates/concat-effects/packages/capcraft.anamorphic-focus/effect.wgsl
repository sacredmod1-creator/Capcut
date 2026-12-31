struct Params {amount:f32,size:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let p=m*(uv-vec2<f32>(0.5));let r=length(p*vec2<f32>(1.0,0.65));let mask=smoothstep(0.04+params.size*0.002,0.28+params.size*0.002,r)*k;let rad=0.002+params.depth*0.0004;var rgb=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<8;i++){let b=f32(i)*0.785398;let s=sample(uv+transpose(m)*vec2<f32>(cos(b),sin(b)*0.45)*rad*mask);rgb+=s.rgb*s.a;w+=s.a;}return vec4<f32>(mix(c.rgb,rgb/max(w,0.001),mask),c.a);
}
