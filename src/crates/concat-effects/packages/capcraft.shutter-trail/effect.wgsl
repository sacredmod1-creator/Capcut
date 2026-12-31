struct Params {amount:f32,bpm:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let f=fract(frame.clip_time*params.bpm/60.0);let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let len=exp(-f*6.0)*params.depth*0.0027*k;var rgb=c.rgb*c.a;var w=c.a;
for(var i:i32=1;i<=6;i++){let t=f32(i)/6.0;let d=sample(uv-dir*t*len);let wt=d.a*(1.0-t*0.82)*k;rgb+=d.rgb*wt;w+=wt;}return vec4<f32>(mix(c.rgb,rgb/max(w,0.001),k),c.a);
}
