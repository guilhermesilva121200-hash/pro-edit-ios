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
vec3 f(vec2 p){ float q = floor(s * 16.); float g = sin(s * 3.14159); float ro = s > .40 && s < .60 ? fract((s - .40) * 10.) : 0.; vec2 e = vec2(p.x + (h(vec2(q, 1.)) - .5) * .012 * g, fract(p.y + ro + (h(vec2(q, 2.)) - .5) * .02 * g)); vec3 c = s < .5 ? A(e) : B(e); float k = dot(c, vec3(.3, .59, .11)); c = mix(c, k * vec3(1.10, .97, .78), .55 * g); c *= 1. - .85 * smoothstep(.03, .0, min(e.y, 1. - e.y)) * step(.001, ro); float n = nuvem(vec2(p.x * 1.5 + q * .5, p.y * 1.2 + q * .23)); float i = (exp(-pow((1.05 - p.x) / (.12 + .5 * g * n), 2.)) * 3.6 + exp(-pow((p.x + .02) / (.05 + .22 * g * n), 2.)) * 2.) * g * (.6 + .8 * h(vec2(q, 4.))) + exp(-pow((s - .5) * 13., 2.)) * 3.4 * (.4 + n); c = lux(c, pel(i), i); float r = h(p * 640. + q) - .5; return c + r * .11 * g; }
void main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }