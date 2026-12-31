struct Params {amount:f32,size:f32,roughness:f32,pastel:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let p=floor(uv*frame.size/(1.0+params.size*0.05));let r=hash(p,6.0);let s=sample(uv+vec2<f32>((r-0.5)*0.011,(hash(p,7.0)-0.5)*0.011)*k);let rgb=floor(s.rgb*8.0+0.5)/8.0;let grain=(r-0.5)*params.roughness*0.002;let result=mix(rgb,vec3<f32>(0.93,0.88,0.85),params.pastel*0.005)+grain;return vec4<f32>(mix(c.rgb,result,k*s.a),c.a);
}
