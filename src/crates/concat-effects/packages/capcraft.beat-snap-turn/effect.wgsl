struct Params {amount:f32,bpm:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let beat=fract(frame.clip_time*params.bpm/60.0);let a=sin(beat*15.0)*exp(-beat*6.0)*params.depth*0.004*k;let turn=params.angle*0.0174533;
let p=uv-vec2<f32>(0.5);let aspect=frame.size.x/max(frame.size.y,1.0);
let n=vec2<f32>(p.x*aspect,p.y);let r=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)))*n;
let q=vec2<f32>(r.x/aspect,r.y)/(1.0+abs(a)*max(aspect,1.0/aspect))+vec2<f32>(0.5)+vec2<f32>(cos(turn),sin(turn))*abs(a)*0.08;
return sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));
}
