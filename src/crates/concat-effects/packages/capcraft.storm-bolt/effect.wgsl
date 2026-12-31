struct Params { amount: f32, speed: f32, width: f32 }
fn bolt_x(y: f32, seed: f32) -> f32 {
    let n = y * 11.0;
    let row = floor(n);
    let f = fract(n);
    let a = sin((row + seed * 2.1) * 12.345) * 0.085;
    let b = sin((row + 1.0 + seed * 2.1) * 12.345) * 0.085;
    return 0.64 - y * 0.35 + mix(a,b,f);
}
fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = sample(uv);
    let k = params.amount * 0.01;
    if (k <= 0.0) { return c; }
    let rate = 0.4 + params.speed * 0.011;
    let t = frame.clip_time * rate;
    let tick = floor(t);
    let p = fract(t);
    let env = exp(-pow((p - 0.14) / 0.20, 2.0));
    let x = bolt_x(uv.y,tick);
    let aspect = frame.size.x / max(frame.size.y,1.0);
    let d = abs(uv.x - x) * aspect;
    let core = 0.0015 + params.width * 0.000035;
    let trunk = exp(-d / core) + 0.45 * exp(-d / (0.022 + core));
    let branch_x = bolt_x(0.33,tick) + (uv.y - 0.33)*0.42 + sin(uv.y * 47.0 + tick)*0.018;
    let branch = exp(-abs(uv.x - branch_x) * aspect / (core * 0.7)) *
        smoothstep(0.33,0.36,uv.y) * (1.0-smoothstep(0.57,0.60,uv.y));
    let glow = min(1.4,(trunk+branch*0.65)*env*k);
    return vec4<f32>(c.rgb + vec3<f32>(0.28,0.72,1.2)*glow*c.a,c.a);
}
