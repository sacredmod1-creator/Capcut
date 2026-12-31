struct Params {amount:f32,speed:f32,depth:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.45+params.speed*0.023);let w=0.21+params.width*0.0019;let cx=0.5+sin(t)*0.085;let side=select(-1.0,1.0,uv.x>cx);let main=1.0-smoothstep(w-0.012,w+0.012,abs(uv.x-cx));let shift=side*params.depth*0.002;
let q=vec2<f32>(clamp(uv.x+shift,0.0,1.0),clamp((uv.y-0.5)/(0.78+main*0.22)+0.5,0.0,1.0));
let s=sample(q);let shadow=0.46+main*0.54;return vec4<f32>(mix(c.rgb,mix(s.rgb*shadow,c.rgb,main),k*s.a),c.a);
}
