struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let w=0.13+params.width*0.0018;let tile=floor(uv.x*3.0);let f=fract(uv.x*3.0);let t=frame.clip_time*(0.6+params.speed*0.03);let q=vec2<f32>(clamp(0.5+(f-0.5)*0.72+sin(t+tile)*0.15,0.0,1.0),uv.y);
let s=sample(q);let p=params.hue*0.0174533+tile*2.094;let tint=vec3<f32>(0.72)+0.28*cos(vec3<f32>(p,p+2.094,p+4.189));let border=smoothstep(w*0.10,w*0.29,min(f,1.0-f));return vec4<f32>(mix(c.rgb,s.rgb*tint*border,k*s.a),c.a);
}
