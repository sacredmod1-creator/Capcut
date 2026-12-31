struct Params {amount:f32,speed:f32,size:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.4+params.speed*0.028);let p=uv-vec2<f32>(0.5);let w=0.2+params.size*0.0024;var rgb=c.rgb*0.56;
for(var i:i32=3;i>=1;i--){let f=f32(i);let center=vec2<f32>(sin(t+f*0.7),cos(t+f*1.2))*params.depth*0.0013*f;let q=p-center;let scale=w/(1.0+f*0.45);let d=max(abs(q.x),abs(q.y));let inside=1.0-smoothstep(scale-0.008,scale,d);let s=sample(clamp(q/(scale*2.0)+vec2<f32>(0.5),vec2<f32>(0.0),vec2<f32>(1.0)));rgb=mix(rgb,s.rgb,inside*s.a);}
return vec4<f32>(mix(c.rgb,rgb,k),c.a);
}
