struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let asp=frame.size.x/max(frame.size.y,1.0);let q=uv*vec2<f32>(max(asp,0.25),1.0);var glow=0.0;
for(var layer:i32=0;layer<3;layer++){let f=f32(layer);
let scale=(4.0+params.density*0.09)*(1.0+f*0.61);
let t=frame.clip_time*(0.1+params.speed*0.011)*(1.0+f*0.4);
let p=q*scale+vec2<f32>(-t*0.5,t);let cell=floor(p);
let r=vec2<f32>(hash(cell,f+13.0),hash(cell,f+91.0));
let d=length(fract(p)-vec2<f32>(0.20)-r*0.60);
let rad=(0.035+params.size*0.0015)/(1.0+f*0.4);
let core=1.0-smoothstep(rad*0.14,rad,d);
let halo=exp(-pow(d/(rad*0.60),2.0));
glow+=(core*0.40+halo*0.30)*(0.35+r.x*0.65)/(1.0+f*0.2);}
return vec4<f32>(c.rgb+vec3<f32>(0.9,0.65,0.33)*glow*k*smoothstep(0.0,0.02,c.a),c.a);
}
