struct Params {amount:f32,angle:f32,width:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let n=vec2<f32>(cos(a),sin(a));let d=abs(dot(uv-vec2<f32>(0.5),n));let sharp=0.03+params.width*0.0025;let blend=smoothstep(sharp,sharp+0.20,d)*k;
let rad=params.depth*0.00035*blend;var rgb=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<6;i++){let b=f32(i)*1.047198;let z=sample(uv+vec2<f32>(cos(b),sin(b))*rad);rgb+=z.rgb*z.a;w+=z.a;}return vec4<f32>(mix(c.rgb,rgb/max(w,0.001),blend),c.a);
}
