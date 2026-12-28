// Recorta a pessoa do fundo. Le quadros RGB pela entrada (2L x 2A, 3 bytes por ponto) e devolve a transparencia (1 byte por ponto) pela saida.
// Modelo: Robust Video Matting (Peter Lin e outros, GPL-3.0). Motor: ncnn (Tencent, BSD-3).
// uso: corte <rvm.param> <rvm.bin> <largura pequena> <altura pequena> <fios>
#include "net.h"
#include "cpu.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <string>
#include <vector>
#include <io.h>
#include <fcntl.h>
#include <windows.h>
#include <time.h>
static bool le(unsigned char* p, size_t n){ while (n) { ssize_t k = _read(0, p, (unsigned)(n > 1 << 20 ? 1 << 20 : n)); if (k <= 0) return false; p += k; n -= k; } return true; }
static bool manda(const unsigned char* p, size_t n){ while (n) { ssize_t k = _write(1, p, (unsigned)(n > 1 << 20 ? 1 << 20 : n)); if (k <= 0) return false; p += k; n -= k; } return true; }
#include "objeto.h"
static void troca(std::string& s, const std::string& a, int v){ std::string b = std::to_string(v); size_t i = 0; while ((i = s.find(a, i)) != std::string::npos) { size_t f = i + a.size(); if (f < s.size() && s[f] >= '0' && s[f] <= '9') { i = f; continue; } s.replace(i, a.size(), b); i += b.size(); } }
int main(int n, char** a){ _setmode(0, _O_BINARY); _setmode(1, _O_BINARY); SetPriorityClass(GetCurrentProcess(), BELOW_NORMAL_PRIORITY_CLASS); if (n > 1 && !strcmp(a[1], "objeto")) return ob::roda(n, a); if (n < 6) return 2; int w = atoi(a[3]), h = atoi(a[4]), fios = atoi(a[5]); const int W = 2 * w, H = 2 * h;
  if (w % 16 || h % 16 || w < 64 || h < 64) return 3;
  FILE* f = fopen(a[1], "rb"); if (!f) return 4; std::string t; char b[4096]; size_t k; while ((k = fread(b, 1, sizeof b, f)) > 0) t.append(b, k); fclose(f);
  for (int d = 16; d >= 1; d /= 2) { troca(t, "@h" + std::to_string(d), H / d); troca(t, "@w" + std::to_string(d), W / d); } troca(t, "@H", H); troca(t, "@W", W); if (t.find('@') != std::string::npos) return 5;
  ncnn::set_cpu_powersave(getenv("PE_TODOS") ? 0 : 2); ncnn::Net net; net.opt.num_threads = fios; net.opt.use_vulkan_compute = false; net.opt.lightmode = true; if (net.load_param_mem(t.c_str()) || net.load_model(a[2])) return 6;
  ncnn::Mat r[4] = { ncnn::Mat(w / 2, h / 2, 16), ncnn::Mat(w / 4, h / 4, 20), ncnn::Mat(w / 8, h / 8, 40), ncnn::Mat(w / 16, h / 16, 64) }; for (auto& m : r) m.fill(0.f);
  static const float me[3] = {.485f, .456f, .406f}, de[3] = {1 / .229f, 1 / .224f, 1 / .225f};
  std::vector<unsigned char> px((size_t)W * H * 3), al((size_t)W * H); static const char* I[4] = {"r1i","r2i","r3i","r4i"}; static const char* O[4] = {"r1o","r2o","r3o","r4o"}; const unsigned char ok = 'K'; if (!manda(&ok, 1)) return 0;
  while (le(px.data(), px.size())) { timespec t0, t1; clock_gettime(CLOCK_MONOTONIC, &t0);
    ncnn::Mat g(W, H, 3), m(w, h, 3); for (int c = 0; c < 3; c++) { for (int y = 0; y < H; y++) { float* o = g.channel(c).row(y); const unsigned char* s = px.data() + (size_t)y * W * 3 + c; for (int x = 0; x < W; x++) o[x] = s[3 * x] * (1.f / 255.f); }
      for (int y = 0; y < h; y++) { float* o = m.channel(c).row(y); const float* s = g.channel(c).row(2 * y); const float* z = g.channel(c).row(2 * y + 1); for (int x = 0; x < w; x++) o[x] = (s[2 * x] + s[2 * x + 1] + z[2 * x] + z[2 * x + 1]) * .25f, o[x] = (o[x] - me[c]) * de[c]; } }
    ncnn::Extractor e = net.create_extractor(); e.input("src2", g); e.input("src1", m); for (int i = 0; i < 4; i++) e.input(I[i], r[i]); ncnn::Mat p; for (int i = 3; i >= 0; i--) { ncnn::Mat q; if (e.extract(O[i], q)) return 7; r[i] = q; } if (e.extract("pha", p)) return 7;
    if (p.w != W || p.h != H) return 8; for (int y = 0; y < H; y++) { const float* s = p.channel(0).row(y); unsigned char* o = al.data() + (size_t)y * W; for (int x = 0; x < W; x++) { float v = s[x] * 255.f + .5f; o[x] = v < 0 ? 0 : v > 255 ? 255 : (unsigned char)v; } }
    if (!manda(al.data(), al.size())) return 0; clock_gettime(CLOCK_MONOTONIC, &t1); if (getenv("PE_TEMPO")) fprintf(stderr, "%.0f ms\n", (t1.tv_sec - t0.tv_sec) * 1e3 + (t1.tv_nsec - t0.tv_nsec) / 1e6); }
  return 0; }
