struct Params {amount:f32,size:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let mat=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let p=mat*(uv-vec2<f32>(0.5));let grid=8.0+(100.0-params.size)*0.22;
let q=fract(p*grid)-vec2<f32>(0.5);let r=length(q);let bend=q*max(0.0,0.5-r)*params.depth*0.02*k;
let s=sample(clamp(uv-transpose(mat)*bend/grid,vec2<f32>(0.0),vec2<f32>(1.0)));let edge=exp(-pow((r-0.42)/0.04,2.0))*0.12*k;
return vec4<f32>(s.rgb+edge*aa,s.a);
}
