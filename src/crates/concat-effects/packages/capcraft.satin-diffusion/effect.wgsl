struct Params {amount:f32,size:f32,threshold:f32,glow:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let rad=(0.002+params.size*0.00018);let asp=frame.size.y/max(frame.size.x,1.0);
var blur=vec3<f32>(0.0);var w=0.0;
for(var i:i32=0;i<8;i++){let a=f32(i)*0.785398;let s=sample(uv+vec2<f32>(cos(a)*asp,sin(a))*rad);let hit=smoothstep(params.threshold*0.008,params.threshold*0.008+0.22,dot(s.rgb,vec3<f32>(0.2126,0.7152,0.0722)));let wt=s.a*hit;blur+=s.rgb*wt;w+=wt;}
let soft=blur/max(w,0.01);let bloom=soft*min(w/4.0,1.0)*params.glow*0.005;
return vec4<f32>(c.rgb+(bloom*0.8+max(soft-c.rgb,vec3<f32>(0.0))*0.22)*k*aa,c.a);
}
