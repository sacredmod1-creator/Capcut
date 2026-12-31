struct Params {amount:f32,speed:f32,angle:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let t=frame.clip_time*(0.4+params.speed*0.021);let p=m*(uv-vec2<f32>(0.5))+vec2<f32>(sin(t)*0.14,cos(t)*0.17);
let g=5.0+params.width*0.065;let window=exp(-pow(length(p)/0.47,4.0));let bar=1.0-smoothstep(0.02,0.12,abs(fract(p.x*g+0.5)-0.5));let cross=1.0-smoothstep(0.02,0.1,abs(p.y));
let light=window*(1.0-max(bar,cross)*0.8);return vec4<f32>(c.rgb*(1.0-0.45*k*(1.0-light))+vec3<f32>(0.13,0.24,0.42)*light*k*aa,c.a);
}
