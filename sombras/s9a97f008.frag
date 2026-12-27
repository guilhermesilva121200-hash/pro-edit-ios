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
vec3 f(vec2 p){ float k = io(s) * 4.; float v = (io(s + .03) - io(s - .03)) * 2.6; vec3 c = vec3(0.); float j = sorte(p); for (int i = 0; i < 22; i++) { float y = p.y - k + ((float(i) + j) / 22. - .5) * v; float n = floor(-y + 1e-4); float f = fract(y); vec3 q = mod(-floor(y), 2.) < .5 ? (y < -3.001 + 1. ? B(vec2(p.x, f)) : A(vec2(p.x, f))) : (y < -1.5 ? B(vec2(p.x, f)) : A(vec2(p.x, f))); c += q * smoothstep(0., .012, min(f, 1. - f)); } return c / 22.; }
void main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }