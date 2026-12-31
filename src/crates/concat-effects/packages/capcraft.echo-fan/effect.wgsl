struct Params {amount:f32,bpm:f32,phase:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let axis=vec2<f32>(cos(a)/aspect,sin(a));
    let t=fract(frame.clip_time*params.bpm/60.0+params.phase*0.01);
    let impulse=exp(-t*4.2);
    let spacing=0.010+0.035*impulse;
    var rgb=vec3<f32>(0.0);var sum=0.0;
    for(var i:i32=1;i<=4;i+=1){
        let fi=f32(i);
        let p=vec2<f32>(0.5)+(uv-vec2<f32>(0.5))/(1.0+fi*0.023*k)+axis*spacing*fi*k;
        let g=sample(clamp(p,vec2<f32>(0.0),vec2<f32>(1.0)));
        let w=(5.0-fi)/10.0*g.a;
        let tint=mix(vec3<f32>(0.85,1.0,1.17),vec3<f32>(1.14,0.91,0.72),fi/4.0);
        rgb+=g.rgb*tint*w;sum+=w;
    }
    let echo=rgb/max(sum,0.00001);
    let m=0.56*k*(0.22+0.78*impulse)*min(sum,1.0);
    return vec4<f32>(mix(c.rgb,echo,m),c.a);
}
