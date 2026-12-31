struct Params {amount:f32,bpm:f32,phase:f32,reach:f32}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=.0){return c;}
    let t=fract(frame.clip_time*params.bpm/60.0+params.phase*0.01);
    let burst=exp(-t*7.5)*k;
    let range=burst*(0.06+params.reach*0.0040);
    let p=uv-vec2<f32>(0.5);
    var rgb=vec3<f32>(0.0);var aa=0.0;var ws=0.0;
    for(var i:i32=0;i<11;i+=1){
      let f=f32(i)/10.0;
      let g=sample(vec2<f32>(0.5)+p*(1.0-range*f));
      let w=1.0-0.57*f;
      rgb+=g.rgb*g.a*w;aa+=g.a*w;ws+=w;
    }
    return vec4<f32>(rgb/max(aa,0.00001),aa/ws);
}
