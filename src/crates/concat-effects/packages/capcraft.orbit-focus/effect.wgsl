struct Params {amount:f32,speed:f32,radius:f32,drift:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let t=frame.clip_time*(0.27+params.speed*0.016);
    let offset=vec2<f32>(sin(t),cos(t*0.81))*params.drift*0.0016;
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0)-offset;
    let d=length(p);
    let radius=params.radius*0.01;
    let fade=smoothstep(radius,radius+0.21,d)*k;
    if(fade<=0.001){return c;}
    let scale=vec2<f32>(1.0/aspect,1.0)*0.021*fade;
    var rgb=c.rgb*c.a*2.0;var aa=c.a*2.0;var norm=2.0;
    for(var i:i32=0;i<20;i+=1){
        let n=f32(i);
        let a=n*2.39996323;
        let pos=vec2<f32>(cos(a),sin(a))*sqrt((n+0.5)/20.0)*scale;
        let g=sample(clamp(uv+pos,vec2<f32>(0.0),vec2<f32>(1.0)));
        let w=1.0-0.40*n/20.0;
        rgb+=g.rgb*g.a*w;aa+=g.a*w;norm+=w;
    }
    return vec4<f32>(rgb/max(aa,0.00001),aa/norm);
}
