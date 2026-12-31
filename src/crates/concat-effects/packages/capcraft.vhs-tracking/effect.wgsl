struct Params {amount:f32,speed:f32,width:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.015);let y=fract(t);let d=uv.y-y;let w=0.014+params.width*0.0018;let band=exp(-pow(d/w,2.0));
let row=floor(uv.y*frame.size.y*0.5);let jitter=(hash(vec2<f32>(row,0.0),floor(t*20.0))-0.5)*0.24*params.depth*0.01*band*k;
let s=sample(clamp(uv+vec2<f32>(jitter,0.0),vec2<f32>(0.0),vec2<f32>(1.0)));let grain=(hash(floor(uv*frame.size*0.5),floor(t*12.0))-0.5)*band*k*0.23;
return vec4<f32>(s.rgb+grain*smoothstep(0.0,0.01,s.a),s.a);
}
