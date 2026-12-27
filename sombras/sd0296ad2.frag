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
vec3 f(vec2 p){ float g = sin(s * 3.14159); vec2 o = vec2(1.1 - s * 1.2, .80 - .12 * s); vec2 e = (p - o) * vec2(asp, 1.); float r = length(e); vec3 l = vec3(1., .90, .72) * (.030 / (r + .035)) + vec3(1., .78, .50) * exp(-r * 4.5) * .7; float an = atan(e.y, e.x); l += vec3(1., .85, .65) * pow(abs(cos(an * 3. + .4)), 60.) * exp(-r * 5.) * .8 + vec3(.45, .68, 1.) * exp(-abs(e.y) * 42.) * exp(-abs(e.x) * 1.6) * .75; vec2 c = vec2(.5) - o; for (int k = 0; k < 6; k++) { float z = float(k); vec2 h0 = o + c * (.55 + z * .34); float d = length((p - h0) * vec2(asp, 1.)); float w = .030 + .045 * h(vec2(z, 2.)); vec3 t = .5 + .5 * cos(6.28318 * (z * .21 + vec3(0., .33, .67))); l += t * (smoothstep(w, w * .86, d) * .16 + smoothstep(w * .10, 0., abs(d - w * .92)) * .16); } return lux(misto(p, smoothstep(.40, .60, s)), l * g, g * .4); }
void main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }