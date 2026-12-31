struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=3.0+params.density*0.08;let t=frame.clip_time*(0.2+params.speed*0.02);let p=uv*n+vec2<f32>(sin(t)*0.13,-t);let id=floor(p);let r=vec2<f32>(hash(id,11.0),hash(id,19.0));let q=fract(p)-vec2<f32>(0.25)-r*0.5;let z=q/(0.08+params.size*0.002);let a=atan2(z.y,z.x)+r.x*6.28+t;let d=length(z);let ray=pow(abs(cos(a*3.0)),18.0)*(1.0-smoothstep(0.6,1.0,d));
let branch=pow(abs(cos(a*6.0)),21.0)*exp(-pow((d-0.55)/0.11,2.0))*0.55;return vec4<f32>(c.rgb+vec3<f32>(0.65,0.83,0.97)*(ray+branch)*k*0.70*aa,c.a);
}
