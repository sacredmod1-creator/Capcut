struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let grid=vec2<f32>(max(3.0,7.0*aspect),7.0);
    let col=floor(uv.x*grid.x);
    let drift=frame.clip_time*(0.10+0.007*params.speed)*(0.65+0.35*hash(vec2<f32>(col,1.0),85.0));
    let pos=uv*grid-vec2<f32>(0.0,drift);
    let cell=floor(pos);
    let rand=hash(cell,86.0);
    if(rand>0.10+params.density*0.0068){return c;}
    let center=vec2<f32>(0.23+0.54*hash(cell,87.0),0.30+0.40*hash(cell,88.0));
    let d=fract(pos)-center;
    let drop=d*vec2<f32>(0.83,1.12);
    let radius=0.12+params.size*0.0022;
    let r=length(drop);
    let cover=1.0-smoothstep(radius*0.91,radius+0.015,r);
    if(cover<=0.0){return c;}
    let refr=sample(clamp(uv-d/grid*0.62*k,vec2<f32>(0.0),vec2<f32>(1.0)));
    let rim=exp(-pow((r-radius*0.87)/0.033,2.0));
    let spec=exp(-dot(drop-vec2<f32>(-radius*0.35,-radius*0.35),drop-vec2<f32>(-radius*0.35,-radius*0.35))*900.0);
    let shade=0.12*rim*smoothstep(-radius,radius,drop.y);
    let tinted=refr.rgb*(1.0-shade)+vec3<f32>(spec*0.68+0.095*rim)*smoothstep(0.0,0.02,refr.a);
    return vec4<f32>(mix(c.rgb,tinted,cover*k),mix(c.a,refr.a,cover*k));
}
