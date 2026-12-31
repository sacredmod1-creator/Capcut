struct Params {amount:f32,size:f32,depth:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}let aa=smoothstep(0.0,0.01,c.a);

let a=params.angle*0.0174533;let m=mat2x2<f32>(vec2<f32>(cos(a),sin(a)),vec2<f32>(-sin(a),cos(a)));let n=6.0+(100.0-params.size)*0.25;let p=m*(uv-vec2<f32>(0.5))*n;let cell=floor(p);var nearest=99.0;var second=99.0;var at=cell;
for(var y:i32=-1;y<=1;y++){for(var x:i32=-1;x<=1;x++){let id=cell+vec2<f32>(f32(x),f32(y));let r=vec2<f32>(hash(id,6.0),hash(id,9.0));let center=id+vec2<f32>(0.18)+r*0.64;let d=length(p-center);if(d<nearest){second=nearest;nearest=d;at=center;}else{second=min(second,d);}}}
let s=sample(clamp(transpose(m)*(at/n)+vec2<f32>(0.5),vec2<f32>(0.0),vec2<f32>(1.0)));let lead=smoothstep(0.03,0.04+params.depth*0.002,second-nearest);return vec4<f32>(mix(c.rgb,s.rgb*lead,k*s.a),c.a);
}
