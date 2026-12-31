struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let asp=frame.size.x/max(frame.size.y,1.0);let p=uv*vec2<f32>(max(asp,0.25),1.0)*vec2<f32>(6.0+params.density*0.065);
let t=frame.clip_time*(0.3+params.speed*0.020);let q=p+vec2<f32>(sin(p.y*0.6+t)*0.27,-t);let cell=floor(q);var outColor=c.rgb;
for(var j:i32=-1;j<=1;j++){for(var i:i32=-1;i<=1;i++){let id=cell+vec2<f32>(f32(i),f32(j));
let r=vec2<f32>(hash(id,12.0),hash(id,21.0));
let x=q-id-vec2<f32>(0.2)-r*0.6;
let a=r.x*6.283+t*1.25;let local=vec2<f32>(x.x*cos(a)-x.y*sin(a),x.x*sin(a)+x.y*cos(a));
let sz=0.055+params.size*0.0018;let d=length(local/vec2<f32>(sz,sz*0.51));
let petal=1.0-smoothstep(0.78,1.0,d);
let tint=mix(vec3<f32>(0.60,0.07,0.17),vec3<f32>(1.0,0.45,0.55),r.y);
outColor=mix(outColor,tint,petal*k*0.8*smoothstep(0.0,0.01,c.a));}}
return vec4<f32>(outColor,c.a);
}
