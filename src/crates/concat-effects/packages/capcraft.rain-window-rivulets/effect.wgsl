struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let t=frame.clip_time*(0.2+params.speed*0.035);let n=4.0+params.density*0.075;let grid=vec2<f32>(n,n*0.65);let p=uv*grid+vec2<f32>(0.0,-t);let id=floor(p);let r=vec2<f32>(hash(id,4.0),hash(id,9.0));let q=fract(p)-vec2<f32>(0.23)-r*0.54;let rad=0.035+params.size*0.0018;let d=length(q*vec2<f32>(1.0,0.4));let droplet=1.0-smoothstep(rad*0.75,rad,d);let s=sample(uv-q/grid*droplet*0.6*k);let rim=exp(-pow((d-rad)/(rad*0.15),2.0));return vec4<f32>(mix(c.rgb,s.rgb,droplet*k*s.a)+vec3<f32>(0.48,0.68,0.76)*rim*k*0.30*aa,c.a);
}
