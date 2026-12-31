struct Params {amount:f32,angle:f32,depth:f32,patina:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a))*(0.002+params.depth*0.00008);
let x=sample(uv+dir);let y=sample(uv-dir);let l=dot((x.rgb-y.rgb)*min(x.a,y.a),vec3<f32>(0.2126,0.7152,0.0722));let base=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));
let metal=mix(vec3<f32>(0.63,0.35,0.18),vec3<f32>(0.25,0.51,0.43),params.patina*0.009);let rgb=metal*(0.55+base*0.7)+l*0.8;
return vec4<f32>(mix(c.rgb,clamp(rgb,vec3<f32>(0.0),vec3<f32>(1.0)),k*aa),c.a);
}
