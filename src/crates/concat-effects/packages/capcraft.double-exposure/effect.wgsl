struct Params {amount:f32,angle:f32,offset:f32,hue:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let q=uv+vec2<f32>(cos(a),sin(a))*params.offset*0.0018*k;
let s=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));let ph=params.hue*0.0174533;
let tint=vec3<f32>(0.78)+0.22*cos(vec3<f32>(ph,ph+2.0944,ph+4.1888));
let ghost=s.rgb*tint;return vec4<f32>(mix(c.rgb,(c.rgb*0.55+ghost*0.85),k*0.65*s.a),c.a);
}
