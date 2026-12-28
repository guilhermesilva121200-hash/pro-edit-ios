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
vec4 fx(vec2 p){ float k = kn[0] * .01; float q = floor(t * 16.); vec2 o = p; o.y += (h(vec2(q, 1.)) - .5) * .00012 * kn[2]; o.x += (h(vec2(q, 2.)) - .5) * .00006 * kn[2]; vec4 c = C(o); float y = lu(c.rgb); if (kn[3] > .5) c.rgb = mix(c.rgb, y * vec3(1.08, .96, .78), .75 * min(k, 1.)); c.rgb *= 1. - .10 * k * h(vec2(q, 5.)); float r = h(vec2(q, 7.)); c.rgb += smoothstep(.0016, 0., abs(p.x - r)) * .0055 * kn[1] * step(.5, h(vec2(q, 8.))); vec2 s = floor(p * vec2(70. * asp, 70.)); vec2 z = fract(p * vec2(70. * asp, 70.)) - .5; c.rgb -= step(.9994 - kn[1] * .000008, h(s + q)) * smoothstep(.34, .2, length(z) + (ns(p * 420. + q) - .5) * .5) * .75 * k; c.rgb *= 1. - .8 * min(k, 1.2) * dot(p - .5, p - .5); c.rgb = clamp(c.rgb, 0., 1.); return P(c); }
void main(){ vec4 r = fx((vec2(u.x, 1. - u.y) - tl.xy) / tl.zw); gl_FragColor = clamp(r, 0., 1.); }