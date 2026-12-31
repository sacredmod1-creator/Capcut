struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.024);let n=2.0+params.density*0.045;let p=uv*n+vec2<f32>(sin(t+uv.y*4.0)*0.23,t);let id=floor(p);let r=vec2<f32>(hash(id,12.0),hash(id,21.0));let q=fract(p)-vec2<f32>(0.27)-r*0.46;let rad=0.07+params.size*0.0017;let d=length(q);let inside=1.0-smoothstep(rad*0.90,rad,d);let s=sample(clamp(uv-q/n*inside*0.40*k,vec2<f32>(0.0),vec2<f32>(1.0)));let rim=exp(-pow((d-rad)/(rad*0.13),2.0));return vec4<f32>(mix(c.rgb,s.rgb,inside*k*s.a)+vec3<f32>(0.49,0.77,0.89)*rim*k*0.42*aa,c.a);
}
