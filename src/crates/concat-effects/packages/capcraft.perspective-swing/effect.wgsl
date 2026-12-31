struct Params { amount: f32, speed: f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let k=params.amount*0.01;
    if(k<=0.0){return sample(uv);}
    let t=frame.clip_time*(0.5+params.speed*0.024);
    let yaw=sin(t*2.4)*k*0.57;
    let cs=cos(yaw);
    let sn=sin(yaw);
    let p=uv-vec2<f32>(0.5);
    // Inverse of a shallow-perspective card projection, with crop padding.
    let zoom=1.0+abs(sn)*0.28;
    let x=p.x/zoom;
    let y=p.y/zoom;
    let denom=max(0.45,cs+0.65*x*sn);
    let src=vec2<f32>(0.5)+vec2<f32>(x/denom,y*cs/denom);
    return sample(clamp(src,vec2<f32>(0.0),vec2<f32>(1.0)));
}
