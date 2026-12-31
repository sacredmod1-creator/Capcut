struct Params {amount:f32,speed:f32,bend:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let t=frame.clip_time*(0.25+params.speed*0.016);
let center=fract(t);let d=uv.y-center;let width=0.025+params.width*0.0014;
let envelope=exp(-pow(d/width,2.0));let shift=sin(d/width*3.2)*envelope*params.bend*0.0011*k;
let q=clamp(uv+vec2<f32>(shift,0.0),vec2<f32>(0.0),vec2<f32>(1.0));
let s=sample(q);let fringe=sample(clamp(q+vec2<f32>(0.01*k*envelope,0.0),vec2<f32>(0.0),vec2<f32>(1.0)));
let rgb=vec3<f32>(mix(s.r,fringe.r,fringe.a*k*envelope),s.g,s.b);
return vec4<f32>(rgb*(1.0-k*envelope*0.17)+vec3<f32>(0.02,0.11,0.15)*envelope*k*smoothstep(0.0,0.01,s.a),s.a);
}
