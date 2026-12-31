struct Params {detail:f32}
fn stylized_cut(uv:vec2<f32>,p:f32)->vec4<f32>{
let k=params.detail*.01;let gate=sin(p*3.14159265);
let a=p*gate*k*.45;var x=vec4<f32>(0.);var y=vec4<f32>(0.);let q=uv-.5;for(var i:i32=0;i<5;i++){let f=f32(i)/4.;let v=vec2<f32>(q.x*cos(a*f)-q.y*sin(a*f),q.x*sin(a*f)+q.y*cos(a*f));x+=from_at(v+.5)*.2;y+=to_at(vec2<f32>(v.x,q.y)+.5)*.2;}return mix(x,y,p);
}
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
let p=clamp(progress,0.,1.);
if(p<=0.){return from_at(uv);}if(p>=1.){return to_at(uv);}
let x=stylized_cut(uv,p);
return mix(mix(from_at(uv),x,smoothstep(0.,.09,p)),to_at(uv),smoothstep(.91,1.,p));
}