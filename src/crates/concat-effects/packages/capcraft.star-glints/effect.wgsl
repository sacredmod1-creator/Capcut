struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}

let asp=frame.size.x/max(frame.size.y,1.0);
let n=5.0+params.density*0.10;let grid=vec2<f32>(n*max(asp,0.25),n);
let p=uv*grid;let cell=floor(p);var light=0.0;
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){
let id=cell+vec2<f32>(f32(x),f32(y));let rnd=vec2<f32>(hash(id,9.7),hash(id,17.2));
let center=id+vec2<f32>(0.2)+rnd*0.6;
let anchor=sample(clamp(center/grid,vec2<f32>(0.0),vec2<f32>(1.0)));
let l=dot(anchor.rgb,vec3<f32>(0.2126,0.7152,0.0722));
let q=abs(p-center)/(0.23+params.size*0.006);
let axis=max(exp(-q.x*26.0-q.y*4.0),exp(-q.y*26.0-q.x*4.0));
let diag=exp(-abs(q.x-q.y)*32.0-(q.x+q.y)*11.0);
let flicker=pow(0.5+0.5*sin(frame.clip_time*(1.2+params.speed*0.09)+rnd.x*6.28),3.0);
light+=min(1.0,axis+diag*0.35)*flicker*smoothstep(0.27,0.60,l)*anchor.a;
}}
return vec4<f32>(c.rgb+vec3<f32>(0.95,0.76,0.44)*light*k*1.25*smoothstep(0.0,0.01,c.a),c.a);
}
