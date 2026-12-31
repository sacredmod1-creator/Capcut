struct Params {amount:f32,contrast:f32,grain:f32,cyan:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));let v=clamp((l-0.5)*(1.0+params.contrast*0.02)+0.5,0.0,1.0);
let g=(hash(floor(uv*frame.size),2.0)-0.5)*params.grain*0.0018;let ink=mix(vec3<f32>(0.055,0.10,0.30),vec3<f32>(0.03,0.38,0.55),params.cyan*0.01);return vec4<f32>(mix(c.rgb,mix(ink,vec3<f32>(0.9,0.94,0.91),v)+g,k*aa),c.a);
}
