struct Params { amount:f32, speed:f32, size:f32, warmth:f32 }
fn hex(p:vec2<f32>)->f32{
    let q=abs(p); return max(q.x*0.8660254+q.y*0.5,q.y);
}
fn effect(uv:vec2<f32>)->vec4<f32>{
    let c=sample(uv);let k=params.amount*0.01;if(k<=0.0){return c;}
    let aspect=frame.size.x/max(frame.size.y,1.0);
    let grid=vec2<f32>(max(4.0,7.0*aspect),7.0);
    let drift=frame.clip_time*(0.09+params.speed*0.005);
    var light=vec3<f32>(0.0);
    let pos=uv*grid+vec2<f32>(0.23*sin(drift),drift);
    let base=floor(pos);
    for(var yi:i32=-1;yi<=1;yi+=1){
      for(var xi:i32=-1;xi<=1;xi+=1){
        let cell=base+vec2<f32>(f32(xi),f32(yi));
        let rand=hash(cell,145.0);
        if(rand<0.45){
          let center=cell+vec2<f32>(0.16+0.68*hash(cell,146.0),0.16+0.68*hash(cell,147.0));
          let r=0.12+params.size*0.0027+0.08*rand;
          let d=hex(pos-center);
          let disc=1.0-smoothstep(r*0.66,r+0.11,d);
          let rim=exp(-pow((d-r*0.91)/0.064,2.0));
          let glint=0.67+0.33*sin(drift*0.72+6.283*hash(cell,148.0));
          let warm=mix(vec3<f32>(0.48,0.77,1.0),vec3<f32>(1.0,0.61,0.22),clamp(params.warmth*0.01+(rand-0.25)*1.1,0.0,1.0));
          light+=warm*(disc*0.21+rim*0.10)*glint;
        }
      }
    }
    return vec4<f32>(c.rgb+light*k*smoothstep(0.0,0.02,c.a),c.a);
}
