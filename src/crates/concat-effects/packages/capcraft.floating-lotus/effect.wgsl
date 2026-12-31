struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=2.0+params.density*0.045;let t=frame.clip_time*(0.15+params.speed*0.015);let p=uv*n+vec2<f32>(t*0.42,sin(t)*0.3);let id=floor(p);let r=vec2<f32>(hash(id,13.0),hash(id,21.0));let q=(fract(p)-vec2<f32>(0.26)-r*0.48)/(0.06+params.size*0.002);let a=atan2(q.y,q.x)+r.x*6.28+t;let d=length(q);let shape=1.0-smoothstep(0.65+0.24*cos(a*6.0),0.83+0.24*cos(a*6.0),d);let center=exp(-d*d*18.0);let col=mix(vec3<f32>(0.96,0.44,0.63),vec3<f32>(1.0,0.88,0.42),center);return vec4<f32>(mix(c.rgb,col,shape*k*0.72*aa),c.a);
}
