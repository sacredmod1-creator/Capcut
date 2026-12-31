struct Params {amount:f32,size:f32,threshold:f32,depth:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let rad=0.002+params.size*0.00022;let l=dot(c.rgb,vec3<f32>(0.2126,0.7152,0.0722));var halo=0.0;
for(var i:i32=0;i<8;i++){let a=f32(i)*0.785398;let s=sample(uv+vec2<f32>(cos(a),sin(a))*rad);let z=dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722));halo+=max(0.0,z-l)*smoothstep(params.threshold*0.006,params.threshold*0.006+0.25,z)*s.a;}return vec4<f32>(c.rgb+vec3<f32>(1.0,0.20,0.055)*halo*params.depth*0.0026*k*aa,c.a);
}
