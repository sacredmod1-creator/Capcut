struct Params {amount:f32,size:f32,speed:f32,paper:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let b=0.045+params.size*0.0010;let tl=vec2<f32>(b,b*0.8);let br=vec2<f32>(1.0-b,1.0-b*2.2);let edge=step(tl.x,uv.x)*step(uv.x,br.x)*step(tl.y,uv.y)*step(uv.y,br.y);
let t=frame.clip_time*(0.6+params.speed*0.026);var q=(uv-tl)/(br-tl);q=q*0.88+vec2<f32>(0.06+sin(t)*0.045,0.06);
let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let paper=vec3<f32>(0.89,0.88,0.86)+vec3<f32>(0.10,0.045,-0.16)*params.paper*0.01;
let grain=(hash(floor(uv*frame.size),11.0)-0.5)*0.035;
return vec4<f32>(mix(c.rgb,mix(paper+grain,s.rgb,edge*s.a),k),c.a);
}
