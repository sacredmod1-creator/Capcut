struct Params { amount: f32, speed: f32, size: f32 }
fn rnd(p:vec2<f32>)->f32{return hash(p,71.0);}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);
    let k=params.amount*0.01;
    if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let rows=14.0;
    let cols=max(1.0,round(rows*aspect));
    let t=frame.clip_time*(0.15+params.speed*0.008);
    let p=vec2<f32>(uv.x*cols+sin(uv.y*6.0+t)*0.45,uv.y*rows+t*2.4);
    let cell=floor(p);let f=fract(p);
    let r=rnd(cell+vec2<f32>(2.3,9.1));
    if(r>k*0.55){return c;}
    let center=vec2<f32>(0.15+0.7*rnd(cell+vec2<f32>(5.0,4.0)),0.22+0.55*rnd(cell+vec2<f32>(7.0,3.0)));
    let d=f-center;
    let radius=0.025+params.size*0.001;
    let dist=length(d*vec2<f32>(1.0,0.8));
    let core=exp(-dist*dist/max(radius*radius,0.0001));
    let bloom=0.35*exp(-dist/(radius*2.5));
    let life=0.5+0.5*sin(t*3.0+r*6.2831);
    let g=(core+bloom)*(0.35+life*0.65)*k;
    return vec4<f32>(c.rgb+vec3<f32>(1.2,0.37,0.06)*g*c.a,c.a);
}
