struct Params {amount:f32,speed:f32,waves:f32,height:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let t=frame.clip_time*(0.8+params.speed*0.045);
let envelope=smoothstep(1.0-params.height*0.009,1.0,uv.y);
let f=8.0+params.waves*0.34;
let wobble=vec2<f32>(sin(uv.y*f+t*2.0+sin(uv.x*10.0+t)),cos(uv.x*f*0.57-t*1.7+sin(uv.y*14.0)));
let q=clamp(uv+k*envelope*wobble*vec2<f32>(0.024,0.009),vec2<f32>(0.0),vec2<f32>(1.0));
let s=sample(q);
return vec4<f32>(s.rgb+vec3<f32>(0.10,0.045,0.012)*k*envelope*smoothstep(0.0,0.01,s.a),s.a);
}
