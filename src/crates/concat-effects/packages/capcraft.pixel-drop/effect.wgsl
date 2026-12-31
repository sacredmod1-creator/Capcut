struct Params {amount:f32,speed:f32,size:f32,density:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let rows=round(24.0-params.size*0.17);
    let grid=vec2<f32>(max(3.0,round(rows*aspect*0.67)),rows);
    let tick=floor(frame.clip_time*(2.0+params.speed*0.075));
    let pos=uv*grid;let cell=floor(pos);
    let h=hash(cell+vec2<f32>(tick*9.0,-tick*3.0),31.0);
    if(h>k*(0.10+params.density*0.0065)){return c;}
    let h2=vec2<f32>(hash(cell+vec2<f32>(tick,1.0),32.0),hash(cell+vec2<f32>(2.0,tick),33.0));
    let shift=floor((h2-vec2<f32>(0.5))*6.0)/grid;
    let blocks=2.0+floor(4.0*hash(cell+vec2<f32>(tick),35.0));
    let pix=floor(fract(pos)*blocks)/blocks;
    let quantized=(cell+pix+0.5/blocks)/grid;
    let p=clamp(mix(uv,quantized,k)+shift*k*0.64,vec2<f32>(0.0),vec2<f32>(1.0));
    let hit=sample(p);
    let bias=vec3<f32>(0.035,0.12,0.17)*(0.45+0.55*h2.x);
    let boundary=1.0-smoothstep(0.018,0.048,min(min(fract(pos).x,1.0-fract(pos).x),min(fract(pos).y,1.0-fract(pos).y)));
    let rgb=hit.rgb*mix(1.0,0.83+0.34*h2.y,k)+bias*boundary*k*smoothstep(0.0,0.02,hit.a);
    return vec4<f32>(rgb,hit.a);
}
