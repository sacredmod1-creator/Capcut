struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
var a=vec4<f32>(0.);var b=vec4<f32>(0.);for(var i=0;i<5;i++){let f=(f32(i)-2.)*.5;a+=from_at(uv+vec2<f32>(p*.38+f*gate*k*.16,0))*.2;b+=to_at(uv-vec2<f32>((1.-p)*.38+f*gate*k*.16,0))*.2;}return mix(a,b,p);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
let entry=mix(from_at(uv),x,smoothstep(0.,.09,p));
return mix(entry,to_at(uv),smoothstep(.91,1.,p));
}
