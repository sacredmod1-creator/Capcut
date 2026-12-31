struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let n=4.0+params.density*0.06;let t=frame.clip_time*(0.28+params.speed*0.023);let q=uv*n+vec2<f32>(sin(uv.y*5.0+t)*0.31,-t);let cell=floor(q);var rgb=c.rgb;
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){let id=cell+vec2<f32>(f32(x),f32(y));let r=vec2<f32>(hash(id,7.0),hash(id,25.0));let p=q-id-vec2<f32>(0.22)-r*0.56;let a=r.x*6.283+t*0.8;let z=vec2<f32>(p.x*cos(a)-p.y*sin(a),p.x*sin(a)+p.y*cos(a))/(0.06+params.size*0.002);let leaf=1.0-smoothstep(0.8,1.0,abs(z.x)+z.y*z.y*2.1);let vein=exp(-abs(z.y)*26.0);let color=mix(vec3<f32>(0.95,0.22,0.04),vec3<f32>(0.94,0.72,0.10),r.y)*(1.0-vein*0.28);rgb=mix(rgb,color,leaf*k*0.75*aa);}}
return vec4<f32>(rgb,c.a);
}
