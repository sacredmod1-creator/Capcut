struct Params {amount:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
let c=sample(uv);let k=params.amount*.01;if(k<=0.){return c;}
let y=luma(c.rgb);let mx=max(max(c.r,c.g),c.b);let mn=min(min(c.r,c.g),c.b);let chroma=mx-mn;let l=(mx+mn)*.5;let sat=clamp(chroma/max(.00001,1.-abs(2.*l-1.)),0.,1.);var hue=0.;let den=max(chroma,.00001);if(mx==c.r){hue=60.*(c.g-c.b)/den;}else if(mx==c.g){hue=60.*((c.b-c.r)/den+2.);}else{hue=60.*((c.r-c.g)/den+4.);}let delta=abs(hue-217.00);let diff=min(delta%360.,360.-delta%360.);let band=(1.-smoothstep(20.,55.,diff))*smoothstep(.07,.22,sat)*smoothstep(.01,.05,chroma);let result=mix(vec3<f32>(y),vec3<f32>(y)+(c.rgb-y)*1.2,band);
return vec4<f32>(mix(c.rgb,clamp(result,vec3<f32>(0.),vec3<f32>(1.)),k),c.a);}
