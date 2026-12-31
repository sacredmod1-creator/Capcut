struct Params {amount:f32,size:f32,depth:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let r=0.001+params.size*0.00018;let x=sample(uv+vec2<f32>(r,0.0));let y=sample(uv-vec2<f32>(r,0.0));let z=sample(uv+vec2<f32>(0.0,r));let w=sample(uv-vec2<f32>(0.0,r));let edge=length((x.rgb-y.rgb)*min(x.a,y.a))+length((z.rgb-w.rgb)*min(z.a,w.a));let g=smoothstep(0.04,0.45,edge*params.depth*0.015);let ph=params.hue*0.0174533;let col=vec3<f32>(0.35)+0.65*cos(vec3<f32>(ph,ph+2.094,ph+4.189));return vec4<f32>(mix(c.rgb,vec3<f32>(1.0)-c.rgb+col*0.18,g*k*aa),c.a);
}
