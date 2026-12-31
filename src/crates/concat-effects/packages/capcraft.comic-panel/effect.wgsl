struct Params {amount:f32,speed:f32,depth:f32,ink:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.5+params.speed*0.024);let shift=uv.y*0.23;let x=uv.x+shift;let panel=floor(x*3.0);let f=fract(x*3.0);let drift=sin(t+panel*1.8)*params.depth*0.0011;
let s=sample(clamp(uv+vec2<f32>(drift,(panel-1.0)*0.085*k),vec2<f32>(0.0),vec2<f32>(1.0)));
let line=1.0-smoothstep(0.006+params.ink*0.0007,0.018+params.ink*0.0011,min(f,1.0-f));
let rgb=mix(s.rgb,vec3<f32>(0.018,0.016,0.025),line);return vec4<f32>(mix(c.rgb,rgb,k*s.a),c.a);
}
