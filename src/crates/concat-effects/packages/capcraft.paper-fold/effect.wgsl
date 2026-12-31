struct Params {amount:f32,speed:f32,angle:f32,width:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let axis=vec2<f32>(cos(a),sin(a));let dir=axis*vec2<f32>(1.0/aspect,1.0);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let t=frame.clip_time*(0.38+params.speed*0.017);
    let crease=0.38*sin(t+0.2);
    let w=0.022+params.width*0.0011;
    let d=(dot(p,axis)-crease)/w;
    let ridge=exp(-d*d*0.6);
    let warp=dir*0.060*k*ridge*sin(d*1.1);
    let hit=sample(clamp(uv+warp,vec2<f32>(0.0),vec2<f32>(1.0)));
    let shading=1.0-0.33*k*exp(-pow((d-0.63)/0.7,2.0));
    let shine=0.28*k*exp(-pow((d+0.33)/0.20,2.0));
    return vec4<f32>(hit.rgb*shading+vec3<f32>(shine)*smoothstep(0.0,0.02,hit.a),hit.a);
}
