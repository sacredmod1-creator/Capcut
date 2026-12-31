struct Params {amount:f32,speed:f32,depth:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.28+params.speed*0.022);let row=floor(uv.y*25.0);let jitter=(hash(vec2<f32>(row,3.0),floor(t*15.0))-0.5)*params.depth*0.0025*k;let s=sample(clamp(uv+vec2<f32>(jitter,0.0),vec2<f32>(0.0),vec2<f32>(1.0)));let pos=fract(t*0.57);let gate=exp(-abs(uv.y-pos)/(0.008+params.width*0.0015));let scan=0.6+0.4*sin(uv.x*80.0);return vec4<f32>(s.rgb*(1.0-gate*0.35*k)+gate*scan*0.25*k*aa,s.a);
}
