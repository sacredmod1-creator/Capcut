struct Params {amount:f32,speed:f32,width:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let normal=vec2<f32>(-dir.y,dir.x);let zone=fract(dot(uv,normal)*9.0+frame.clip_time*(0.2+params.speed*0.016));let gate=1.0-smoothstep(0.1,0.15+params.width*0.006,zone);var brightest=c.rgb;var lum=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));
for(var i:i32=1;i<=6;i++){let s=sample(uv+dir*f32(i)*0.015*gate*k);let l=dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722))*s.a;if(l>lum){lum=l;brightest=s.rgb;}}return vec4<f32>(mix(c.rgb,brightest,gate*k),c.a);
}
