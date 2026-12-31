struct Params {amount:f32,size:f32,angle:f32,gain:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let center=vec2<f32>(0.5)+vec2<f32>(cos(a),sin(a))*0.22;let ray=uv-center;var sum=vec3<f32>(0.0);
for(var i:i32=1;i<=8;i++){let f=f32(i)/8.0;let q=center+ray*(1.0-f*(0.1+params.size*0.009));let s=sample(q);let l=dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722));sum+=s.rgb*s.a*smoothstep(0.25,0.65,l)*(1.0-f*0.8);}
return vec4<f32>(c.rgb+sum*k*aa*params.gain*0.0018,c.a);
}
