struct Params {amount:f32,size:f32,levels:f32,grain:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let r=0.001+params.size*0.00013;var s=c.rgb*c.a;var w=c.a;
for(var i:i32=0;i<6;i++){let a=f32(i)*1.047198;let d=sample(uv+vec2<f32>(cos(a),sin(a))*r);let wt=exp(-length(d.rgb-c.rgb)*4.0)*d.a;s+=d.rgb*wt;w+=wt;}
let tone=floor(s/max(w,0.001)*params.levels+0.5)/params.levels;let grain=(hash(floor(uv*frame.size*0.6),5.0)-0.5)*params.grain*0.0015;
return vec4<f32>(mix(c.rgb,clamp(tone*0.89+0.06+grain,vec3<f32>(0.0),vec3<f32>(1.0)),k*aa),c.a);
}
