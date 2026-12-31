struct Params {amount:f32,bpm:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let a=params.angle*0.0174533+f*6.283;let v=vec2<f32>(cos(a),sin(a));let p=uv-vec2<f32>(0.5);let g=exp(-f*5.0)*params.depth*0.008*k;var rgb=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<6;i++){let z=f32(i)/5.0;let q=vec2<f32>(0.5)+(p-v*g*z*0.16)/(1.0+g*(0.5+z));let s=sample(q);let wt=s.a*(1.0-z*0.6);rgb+=s.rgb*wt;w+=wt;}return vec4<f32>(mix(c.rgb,rgb/max(w,0.001),k),c.a);
}
