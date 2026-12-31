struct Params {amount:f32,size:f32,levels:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a))*(0.002+params.size*0.00022);
let s=sample(uv-dir);let levels=params.levels;let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let l2=dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722));let level=floor(l*levels)/levels;let other=floor(l2*levels)/levels;let shadow=max(other-level,0.0)*s.a;let ink=(c.rgb/max(l,0.03))*level;
return vec4<f32>(mix(c.rgb,clamp(ink*0.82+0.09-shadow*0.58,vec3<f32>(0.0),vec3<f32>(1.0)),k*aa),c.a);
}
