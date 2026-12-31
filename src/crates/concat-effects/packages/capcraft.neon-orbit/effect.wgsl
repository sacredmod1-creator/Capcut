struct Params {amount:f32,speed:f32,width:f32,hue:f32}
fn hue_to_rgb(h:f32)->vec3<f32>{
    let x=abs(fract(vec3<f32>(h)+vec3<f32>(0.0,0.6666667,0.3333333))*6.0-3.0);
    return clamp(x-1.0,vec3<f32>(0.17),vec3<f32>(1.0));
}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let p=(uv-vec2<f32>(0.5))*2.0;
    let r=sqrt(pow(abs(p.x),4.0)+pow(abs(p.y),4.0));
    let width=0.010+params.width*0.00042;
    let angle=atan2(p.y,p.x)/6.2831853+0.5;
    let t=fract(frame.clip_time*(0.10+params.speed*0.007));
    let edge=exp(-pow((r-0.91)/max(width,0.002),2.0));
    let halo=exp(-pow((r-0.91)/(width*3.1),2.0));
    let along=fract(angle-t+1.0);
    let front=exp(-pow((along-0.25)/0.092,2.0));
    let back=exp(-pow((along-0.75)/0.120,2.0));
    let tail=exp(-pow((along-0.13)/0.105,2.0))*0.30;
    let color=hue_to_rgb(fract(params.hue*0.01+0.08*sin(angle*6.283+t*3.0)));
    let glow=k*(edge*0.83+halo*0.23)*(front+0.65*back+tail);
    return vec4<f32>(c.rgb+color*glow*smoothstep(0.0,0.02,c.a),c.a);
}
