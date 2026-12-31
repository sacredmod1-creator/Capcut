struct Params {amount:f32,speed:f32,size:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.25+params.speed*0.026);let n=4.1;let p=uv*n+vec2<f32>(sin(t)*0.28,t*0.35);let id=floor(p);let r=vec2<f32>(hash(id,18.0),hash(id,29.0));let q=fract(p)-vec2<f32>(0.25)-r*0.5;let d=length(q);let rad=0.08+params.size*0.002;let halo=exp(-d*d/(rad*rad));let phase=params.hue*0.0174533+r.x*3.0;let col=vec3<f32>(0.6)+0.4*cos(vec3<f32>(phase,phase+2.094,phase+4.189));return vec4<f32>(c.rgb+col*halo*k*0.45*aa,c.a);
}
