struct Params {amount:f32,speed:f32,width:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let normal=vec2<f32>(cos(a),sin(a));
    let dir=normal*vec2<f32>(1.0/aspect,1.0);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let reach=0.44*min(1.0,aspect)+0.3*max(1.0,aspect);
    let t=frame.clip_time*(0.70+params.speed*0.018);
    let line=sin(t+0.25)*reach*0.71;
    let d=dot(p,normal)-line;
    let w=0.013+params.width*0.0017;
    let band=exp(-pow(d/w,2.0))*k;
    let refraction=sin(d/w*3.1)*band*0.029;
    let q=uv+dir*refraction;
    let split=dir*band*0.018;
    let red=sample(clamp(q+split,vec2<f32>(0.0),vec2<f32>(1.0)));
    let mid=sample(clamp(q,vec2<f32>(0.0),vec2<f32>(1.0)));
    let blue=sample(clamp(q-split,vec2<f32>(0.0),vec2<f32>(1.0)));
    let rim=exp(-pow((d-w*0.31)/max(w*0.085,0.004),2.0))*k*0.23;
    // Don't reveal RGB stored in transparent neighbours.
    let r=mix(mid.r,red.r,red.a);let b=mix(mid.b,blue.b,blue.a);
    let rgb=vec3<f32>(r,mid.g,b)+vec3<f32>(0.20,0.48,0.88)*rim*smoothstep(0.0,0.02,mid.a);
    return vec4<f32>(rgb,mid.a);
}
