struct Params {amount:f32,size:f32,angle:f32,relief:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let p=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)))*(uv*frame.size)/(2.0+params.size*0.13);
let h=sin(p.x*6.283)*0.5+0.5;let v=sin(p.y*6.283)*0.5+0.5;let over=step(0.5,fract((floor(p.x)+floor(p.y))*0.5));let thread=mix(h,v,over);let strength=params.relief*0.006*k;
return vec4<f32>(c.rgb*(1.0-strength*(1.0-thread))+thread*strength*0.21*aa,c.a);
}
