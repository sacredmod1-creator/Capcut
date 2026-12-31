struct Params {amount:f32,speed:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.35+params.speed*0.025)+params.angle*0.0174533;let cut=0.5+0.25*sin(t);let side=select(0.0,1.0,uv.x>cut);let f=select(uv.x/max(cut,0.05),(uv.x-cut)/max(1.0-cut,0.05),side>0.5);let p=abs(f-0.5)*2.0;let slope=(0.15+params.depth*0.004)*k;let y=(uv.y-0.5)/(1.0+slope*p)+0.5;let sampleA=sample(vec2<f32>(f,y));let tint=select(1.0,0.63,side>0.5);let seam=exp(-abs(uv.x-cut)*100.0)*0.10;return vec4<f32>(mix(c.rgb,(sampleA.rgb*tint+seam),k*sampleA.a),c.a);
}
