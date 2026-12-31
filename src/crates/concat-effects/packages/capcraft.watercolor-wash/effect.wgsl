struct Params {amount:f32,size:f32,bleed:f32,paper:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let r=0.002+params.size*0.00025;var sum=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<8;i++){let a=f32(i)*0.785398;let s=sample(uv+vec2<f32>(cos(a),sin(a))*r);let wt=s.a*exp(-length(s.rgb-c.rgb)*(6.0-params.bleed*0.05));sum+=s.rgb*wt;w+=wt;}
let grain=(hash(floor(uv*frame.size/2.5),4.0)-0.5)*params.paper*0.0017;let result=sum/max(w,0.001)*0.83+vec3<f32>(0.13,0.12,0.10)+grain;return vec4<f32>(mix(c.rgb,result,k*aa),c.a);
}
