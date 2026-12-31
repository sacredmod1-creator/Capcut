struct Params {amount:f32, center:f32,width:f32,angle:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let theta=params.angle*0.0174532925;
    let axis=vec2<f32>(-sin(theta),cos(theta));
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let p=(uv-vec2<f32>(0.5))*vec2<f32>(aspect,1.0);
    let d=abs(dot(p,axis)-(params.center-50.0)*0.01);
    let feather=smoothstep(params.width*0.005,params.width*0.005+0.16,d)*k;
    if(feather<=0.0){return c;}
    let step_uv=vec2<f32>(1.0/aspect,1.0)*0.024*feather;
    var sum=c.rgb*c.a*2.2;
    var alpha=2.2*c.a;var ws=2.2;
    for(var i:i32=0;i<24;i+=1){
        let fi=f32(i);
        let a=fi*2.3999632;
        let offset=vec2<f32>(cos(a),sin(a))*sqrt((fi+1.0)/24.0)*step_uv;
        let w=1.0-0.35*fi/24.0;
        let s=sample(clamp(uv+offset,vec2<f32>(0.0),vec2<f32>(1.0)));
        sum+=s.rgb*s.a*w;alpha+=s.a*w;ws+=w;
    }
    return vec4<f32>(sum/max(alpha,0.00001),alpha/ws);
}
