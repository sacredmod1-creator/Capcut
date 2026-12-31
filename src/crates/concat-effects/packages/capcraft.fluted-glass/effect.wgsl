struct Params {amount:f32,columns:f32,speed:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv); let k=params.amount*0.01; if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let a=params.angle*0.0174532925;
    let dir=vec2<f32>(cos(a),sin(a));
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let slid=dot(p,dir)*max(params.columns,1.0)+frame.clip_time*(0.03+params.speed*0.009);
    let cell=fract(slid);
    let wave=sin(cell*6.2831853);
    let edge=exp(-pow((cell-0.10)/0.05,2.0));
    let shade=0.94-0.13*cos(cell*6.2831853);
    let off=dir*vec2<f32>(1.0/aspect,1.0)*(0.025*k*wave);
    let hit=sample(clamp(uv+off,vec2<f32>(0.0),vec2<f32>(1.0)));
    return vec4<f32>(hit.rgb*mix(1.0,shade,k)+vec3<f32>(0.15,0.20,0.25)*edge*k*smoothstep(0.0,0.02,hit.a),hit.a);
}
