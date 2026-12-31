struct Params {amount:f32,size:f32,angle:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let dir=vec2<f32>(cos(a),sin(a));let normal=vec2<f32>(-dir.y,dir.x);var v=0.0;
for(var i:i32=1;i<=3;i++){let f=f32(i)*params.size*0.0007;let s=sample(uv+dir*f);let q=sample(uv-dir*f);let r=sample(uv+normal*f);let u=sample(uv-normal*f);let sum=max(s.rgb-vec3<f32>(0.35),vec3<f32>(0.0))*s.a+max(q.rgb-vec3<f32>(0.35),vec3<f32>(0.0))*q.a+max(r.rgb-vec3<f32>(0.35),vec3<f32>(0.0))*r.a+max(u.rgb-vec3<f32>(0.35),vec3<f32>(0.0))*u.a;v+=dot(sum,vec3<f32>(0.2126,0.7152,0.0722))/f32(i);}return vec4<f32>(c.rgb+vec3<f32>(0.93,0.78,0.51)*v*params.depth*0.0025*k*aa,c.a);
}
