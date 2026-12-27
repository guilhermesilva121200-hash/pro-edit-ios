precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform float s; uniform float asp;
float h(vec2 a){ a = fract(a * vec2(123.34, 456.21)); a += dot(a, a + 45.32); return fract(a.x * a.y); }
float n2(vec2 p){ vec2 i = floor(p); vec2 f = fract(p); f = f * f * (3. - 2. * f); return mix(mix(h(i), h(i + vec2(1., 0.)), f.x), mix(h(i + vec2(0., 1.)), h(i + vec2(1., 1.)), f.x), f.y); }
float nuvem(vec2 p){ float v = 0.; float a = .5; for (int i = 0; i < 5; i++) { v += a * n2(p); p = p * 2.03 + vec2(17.1, 9.2); a *= .5; } return v; }
vec2 M(vec2 p){ return abs(mod(p + 1., 2.) - 1.); }
vec3 A(vec2 p){ return texture2D(a, clamp(p, 0., 1.)).rgb; }
vec3 B(vec2 p){ return texture2D(b, clamp(p, 0., 1.)).rgb; }
vec3 Am(vec2 p){ return A(M(p)); }
vec3 Bm(vec2 p){ return B(M(p)); }
float io(float x){ x = clamp(x, 0., 1.); return x < .5 ? 8. * x * x * x * x : 1. - pow(-2. * x + 2., 4.) / 2.; }
float sai(float x){ return 1. - pow(1. - clamp(x, 0., 1.), 4.); }
float entra(float x){ return pow(clamp(x, 0., 1.), 4.); }
vec3 tela(vec3 c, vec3 l){ return 1. - (1. - c) * (1. - clamp(l, 0., 1.)); }
vec2 gira(vec2 p, float a){ p.x *= asp; float c = cos(a); float n = sin(a); p = mat2(c, n, -n, c) * p; p.x /= asp; return p; }
float sorte(vec2 p){ return h(p * 917. + s); }
vec3 pel(float i){ i = max(i, 0.); return 1. - exp(-vec3(2.5 * i, .50 * pow(i, 1.6), .085 * pow(i, 2.3))); }
float bol(vec2 p, vec2 c, vec2 r){ vec2 d = (p - c) / r; return exp(-dot(d, d)); }
vec3 lux(vec3 c, vec3 l, float i){ c = c * (1. + .10 * min(i, 2.)); return 1. - (1. - min(c, 1.)) * (1. - clamp(l, 0., 1.)); }
vec3 misto(vec2 p, float k){ vec3 x = A(p); vec3 y = B(p); return sqrt(mix(x * x, y * y, k)); }
float ponta(float x){ return smoothstep(0., .16, x) * smoothstep(1., .84, x); }
vec3 f(vec2 p){ float g = sin(s * 3.14159); float q = floor(s * 14.); float l = floor(p.y * mix(6., 34., h(vec2(q, 2.)))); float o = step(.45, h(vec2(l, q))); float d = (h(vec2(l, q + 7.)) - .5) * o * g * .5; vec2 x = M(vec2(p.x + d, p.y)); float w = step(h(vec2(floor(p.x * 7.), l + q)) * .7 + .15, s); float e = .018 * g; vec3 a1 = vec3(Am(x + vec2(e, 0.)).r, Am(x).g, Am(x - vec2(e, 0.)).b); vec3 b1 = vec3(Bm(x + vec2(e, 0.)).r, Bm(x).g, Bm(x - vec2(e, 0.)).b); vec3 c = mix(a1, b1, w); return c * (1. - .16 * g * step(.5, fract(p.y * 160.))) + (h(p * 500. + q) - .5) * .12 * g; }
void main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }