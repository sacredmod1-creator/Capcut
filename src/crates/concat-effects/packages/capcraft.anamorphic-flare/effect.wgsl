struct Params { amount:f32, x:f32, y:f32, warmth:f32 }
fn glow1(d:f32,s:f32)->f32{return exp(-d*d/max(s*s,0.000001));}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv); let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let drift=vec2<f32>(0.035*sin(frame.clip_time*1.6),0.018*sin(frame.clip_time*2.1));
    let source=clamp(vec2<f32>(params.x,params.y)*0.01+drift,vec2<f32>(0.05),vec2<f32>(0.95));
    let p=(uv-source)*vec2<f32>(aspect,1.0);
    let streak=glow1(p.y,0.008+0.006*k)*glow1(p.x,0.46);
    let core=exp(-length(p)*30.0);
    let ghost1=(uv-(vec2<f32>(0.5)+(vec2<f32>(0.5)-source)*0.56))*vec2<f32>(aspect,1.0);
    let ghost2=(uv-(vec2<f32>(0.5)+(source-vec2<f32>(0.5))*0.22))*vec2<f32>(aspect,1.0);
    let halo=0.19*glow1(length(ghost1)-0.068,0.012)+0.12*exp(-dot(ghost2,ghost2)*160.0);
    let color=mix(vec3<f32>(0.26,0.68,1.0),vec3<f32>(1.0,0.52,0.16),params.warmth*0.01);
    let light=(1.32*core+0.85*streak+halo)*k;
    return vec4<f32>(c.rgb+color*light*smoothstep(0.0,0.02,c.a),c.a);
}
