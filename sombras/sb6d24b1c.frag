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
vec3 f(vec2 p){ float q = floor(s * 20.); float g = sin(s * 3.14159); vec2 e = clamp(p + vec2(h(vec2(q, 1.)) - .5, (h(vec2(q, 2.)) - .5) * 2.) * .014 * g, 0., 1.); float n = nuvem(vec2(p.x * 1.3 + q * .7, p.y * .9)); float b = smoothstep(.16, .44, s) * smoothstep(.86, .56, s); float i = b * (.7 + 2.7 * n) + bol(p, vec2(h(vec2(q, 6.)), .5), vec2(.35, 1.2)) * g * 1.4; vec3 c = lux(misto(e, step(.5, s)), pel(i), i); float r = h(vec2(q, 3.)); float w = (nuvem(vec2(p.y * 5., q)) - .5) * .02; c -= smoothstep(.0022, .0006, abs(p.x - r + w)) * .35 * b; vec2 z = floor(p * vec2(150. * asp, 150.)); c -= step(.9975, h(z + q)) * .7 * g; vec2 f = p * vec2(asp, 1.) - vec2(h(vec2(q, 8.)) * asp, h(vec2(q, 9.))); c -= smoothstep(.012, .008, length(f) + .004 * n) * step(.6, h(vec2(q, 11.))) * .8 * b; return c; }
void main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }