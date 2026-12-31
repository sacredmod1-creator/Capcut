struct Params { amount: f32, speed: f32, height: f32 }
fn rand2(p: vec2<f32>) -> f32 { return hash(p,53.0); }
fn smooth_noise(p: vec2<f32>) -> f32 {
    let i = floor(p); let f=fract(p);
    let u = f*f*(vec2<f32>(3.0)-2.0*f);
    return mix(mix(rand2(i),rand2(i+vec2<f32>(1.0,0.0)),u.x),
        mix(rand2(i+vec2<f32>(0.0,1.0)),rand2(i+vec2<f32>(1.0)),u.x),u.y);
}
fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = sample(uv);
    let k = params.amount * 0.01;
    if(k <= 0.0) { return c; }
    let t = frame.clip_time * (0.05 + params.speed*0.003);
    let p = vec2<f32>(uv.x * 4.4 - t,uv.y * 8.0 + t*0.28);
    let n = 0.56*smooth_noise(p)+0.27*smooth_noise(p*2.03+vec2<f32>(3.0,9.0))
        +0.17*smooth_noise(p*4.07-vec2<f32>(7.0,2.0));
    let top = 0.9 - params.height*0.008;
    let density = smoothstep(top, min(1.0,top+0.33),uv.y);
    let a = smoothstep(0.33,0.78,n)*density*k*0.68;
    return vec4<f32>(mix(c.rgb,vec3<f32>(0.57,0.66,0.73),a),c.a);
}
