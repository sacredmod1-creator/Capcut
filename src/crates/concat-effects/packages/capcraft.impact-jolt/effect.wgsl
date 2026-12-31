struct Params { amount:f32,bpm:f32,phase:f32,angle:f32 }
fn effect(uv:vec2<f32>)->vec4<f32>{
    let original=sample(uv);let k=params.amount*0.01;
    if(k<=0.0){return original;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let axis=vec2<f32>(cos(a)/aspect,sin(a));
    let clock=frame.clip_time*params.bpm/60.0+params.phase*0.01;
    let t=fract(clock);let sign=select(1.0,-1.0,fract(floor(clock)*0.5)>0.25);
    let ring=exp(-t*8.0);
    let d=axis*sign*k*0.040*ring*cos(t*19.0);
    let v=axis*k*0.016*ring;
    let margin=max(abs(d.x)+abs(v.x),abs(d.y)+abs(v.y));
    // Dynamic overscan is most pronounced at the impact, then relaxes.
    let center=vec2<f32>(0.5)+(uv-vec2<f32>(0.5))*max(1.0-2.0*margin,0.05)+d;
    var color=vec3<f32>(0.0);var alpha=0.0;var total=0.0;
    for(var i:i32=-2;i<=2;i+=1){
      let f=f32(i);let w=1.0-0.20*abs(f);
      let g=sample(clamp(center+v*f*0.5,vec2<f32>(0.0),vec2<f32>(1.0)));
      color+=g.rgb*g.a*w;alpha+=g.a*w;total+=w;
    }
    return vec4<f32>(color/max(alpha,0.00001),alpha/total);
}
