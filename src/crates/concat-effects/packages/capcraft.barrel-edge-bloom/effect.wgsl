struct Params {amount:f32,depth:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let p=uv-vec2<f32>(0.5);let r=length(p);let d=params.depth*0.012*k;let q=clamp(vec2<f32>(0.5)+p/(1.0+d*r*r),vec2<f32>(0.0),vec2<f32>(1.0));let s=sample(q);let edge=smoothstep(0.25-params.width*0.001,0.65,r);let h=params.hue*0.0174533;let tint=vec3<f32>(0.5)+0.5*cos(vec3<f32>(h,h+2.094,h+4.189));return vec4<f32>(s.rgb*(1.0-edge*0.28*k)+tint*edge*k*0.22*aa,s.a);
}
