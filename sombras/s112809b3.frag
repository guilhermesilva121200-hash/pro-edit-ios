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
vec4 fx(vec2 p){ float a = kn[0] * .01745; float b = kn[1] * .01745; vec2 q = (p - .5) * vec2(asp, 1.); float D = 1.6; vec3 nx = vec3(cos(a), 0., -sin(a)); vec3 ny = vec3(sin(a) * sin(b), cos(b), cos(a) * sin(b)); vec3 nn = cross(nx, ny); vec3 o = vec3(0., 0., D + kn[2] * .016); vec3 r = vec3(q, D); float k = dot(o, nn) / dot(r, nn); if (k <= 0.) return vec4(0.); vec3 z = r * k - o; vec2 e = vec2(dot(z, nx), dot(z, ny)); vec4 c = V(e / vec2(asp, 1.) + .5); float s = pow(max(0., 1. - abs(dot(normalize(vec3(q.x + a * .9, q.y - b * .9, 0.)), vec3(1., 0., 0.)) * length(vec2(q.x + a * .9, q.y - b * .9)) * 2.)), 3.); c.rgb += s * kn[3] * .003 * c.a; return vec4(min(c.rgb, vec3(max(c.a, .0001))), c.a); }
void main(){ vec4 r = fx((vec2(u.x, 1. - u.y) - tl.xy) / tl.zw); gl_FragColor = clamp(r, 0., 1.); }