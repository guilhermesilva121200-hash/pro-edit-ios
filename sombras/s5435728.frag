precision highp float; varying vec2 u; uniform sampler2D s; uniform sampler2D g; uniform float kn[12]; uniform vec3 kc[4]; uniform float t; uniform float asp; uniform vec2 px; uniform vec4 tl; uniform vec2 pt;
float h(vec2 k){ k = fract(k * vec2(123.34, 456.21)); k += dot(k, k + 45.32); return fract(k.x * k.y); }
float ns(vec2 k){ vec2 i = floor(k); vec2 f = fract(k); f = f * f * (3. - 2. * f); return mix(mix(h(i), h(i + vec2(1., 0.)), f.x), mix(h(i + vec2(0., 1.)), h(i + vec2(1.)), f.x), f.y); }
float fb(vec2 k, float n){ float r = 0.; float w = .5; float z = 0.; for (int i = 0; i < 4; i++) { if (float(i) >= n) break; r += ns(k) * w; z += w; w *= .5; k = k * 2.03 + 11.7; } return r / z; }
float lu(vec3 k){ return dot(k, vec3(.299, .587, .114)); }
vec2 R(vec2 k, float w){ float z = cos(w); float y = sin(w); return vec2(k.x * z - k.y * y, k.x * y + k.y * z); }
vec4 S(vec2 k){ k = clamp(k * tl.zw + tl.xy, vec2(.0005), vec2(.9995)); return texture2D(s, vec2(k.x, 1. - k.y)); }
vec4 V(vec2 k){ k = k * tl.zw + tl.xy; vec2 w = min(k, 1. - k) / pt; return texture2D(s, vec2(k.x, 1. - k.y)) * clamp(min(w.x, w.y) + .5, 0., 1.); }
vec4 G(vec2 k){ k = k * tl.zw + tl.xy; return texture2D(g, vec2(k.x, 1. - k.y)); }
vec4 C(vec2 k){ vec4 q = S(k); q.rgb = clamp(q.rgb / max(q.a, .004), 0., 1.); return q; }
vec4 P(vec4 k){ return vec4(k.rgb * k.a, k.a); }
vec3 hs(vec3 k){ vec4 K = vec4(0., -1. / 3., 2. / 3., -1.); vec4 p = mix(vec4(k.bg, K.wz), vec4(k.gb, K.xy), step(k.b, k.g)); vec4 q = mix(vec4(p.xyw, k.r), vec4(k.r, p.yzx), step(p.x, k.r)); float d = q.x - min(q.w, q.y); return vec3(abs(q.z + (q.w - q.y) / (6. * d + 1e-6)), d / (q.x + 1e-6), q.x); }
vec3 sh(vec3 k){ vec3 p = abs(fract(k.xxx + vec3(1., 2. / 3., 1. / 3.)) * 6. - 3.); return k.z * mix(vec3(1.), clamp(p - 1., 0., 1.), k.y); }
vec4 fx(vec2 p){ vec2 a = vec2(kn[0], kn[1]) * .01; vec2 b = vec2(1., 0.) + vec2(kn[2], kn[3]) * .01; vec2 c = vec2(0., 1.) + vec2(kn[4], kn[5]) * .01; vec2 d = vec2(1.) + vec2(kn[6], kn[7]) * .01; vec2 s = a - b + d - c; vec2 d1 = b - d; vec2 d2 = c - d; float dt = d1.x * d2.y - d2.x * d1.y; if (abs(dt) < 1e-5) dt = 1e-5; float gx = (s.x * d2.y - d2.x * s.y) / dt; float hy = (d1.x * s.y - s.x * d1.y) / dt; vec3 m0 = vec3(b.x - a.x + gx * b.x, c.x - a.x + hy * c.x, a.x); vec3 m1 = vec3(b.y - a.y + gx * b.y, c.y - a.y + hy * c.y, a.y); vec3 m2 = vec3(gx, hy, 1.); vec3 r0 = cross(m1, m2); vec3 r1 = cross(m2, m0); vec3 r2 = cross(m0, m1); vec3 q = vec3(p, 1.); vec3 z = vec3(dot(vec3(r0.x, r1.x, r2.x), q), dot(vec3(r0.y, r1.y, r2.y), q), dot(vec3(r0.z, r1.z, r2.z), q)); return V(z.xy / z.z); }
void main(){ vec4 r = fx((vec2(u.x, 1. - u.y) - tl.xy) / tl.zw); gl_FragColor = clamp(r, 0., 1.); }