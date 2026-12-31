struct Params { detail: f32 }
fn transition(uv:vec2<f32>,progress:f32)->vec4<f32>{
    if(progress<=0.0){return from_at(uv);}
    if(progress>=1.0){return to_at(uv);}
    let p=smoothstep(0.0,1.0,progress);
    let q=uv-0.5;
    let r=length(q)/0.707107;
    let a=atan2(q.y,q.x);
    let wave=0.08*sin(a+(3.0+params.detail*0.12)*r);
    let d=r+wave;
    let edge=p*1.24-0.12;
    let m=1.0-smoothstep(edge-0.025,edge+0.025,d);
    return mix(from_at(uv),to_at(uv),m);
    
}
