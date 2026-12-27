precision highp float; varying vec2 u; uniform sampler2D s; uniform vec4 q[2]; uniform float o[2]; uniform vec3 an; uniform float asp; uniform float be; uniform float es;
float h(vec2 a){ a = fract(a * vec2(123.34, 456.21)); a += dot(a, a + 45.32); return fract(a.x * a.y); }
void main(){ vec2 p = vec2(u.x, 1. - u.y); vec4 c = vec4(0.); float j = 0.; vec4 ori = texture2D(s, u);
 for (int i = 0; i < 1; i++) { vec4 z = mix(q[i], q[i + 1], j); float al = mix(o[i], o[i + 1], j); vec2 d = (p - .5 - an.xy - z.xy) * vec2(asp, 1.); float g = -z.w; d = mat2(cos(g), sin(g), -sin(g), cos(g)) * d; d.x -= d.y * an.z; d /= z.z; d.x /= es; vec2 e = d / vec2(asp, 1.) + .5 + an.xy;
  vec2 m = abs(mod(e + 1., 2.) - 1.); vec4 k = texture2D(s, vec2(m.x, 1. - m.y)); if (be > .5) { vec2 f = step(vec2(0.), e) * step(e, vec2(1.)); float v = f.x * f.y; k = be > 1.5 ? mix(ori, k, v) : k * v; } c += k * al; }
 gl_FragColor = c / 1.; }