// Acha rostos numa imagem. Entrada, repetida: largura e altura (int32) e os pontos RGB. Saída: quantos (int32) e, para cada um, x y largura altura certeza (float).
// Modelo: Ultra-Light-Fast-Generic-Face-Detector-1MB, versão RFB (Linzaer, MIT). Motor: ncnn (Tencent, BSD-3).
#include "net.h"
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <vector>
#include <algorithm>
#ifdef _WIN32
#include <io.h>
#include <fcntl.h>
#define rd _read
#define wr _write
#else
#include <unistd.h>
#define rd read
#define wr write
#endif
static bool le(void* d, size_t n) { char* p = (char*)d; while (n) { int k = rd(0, p, (unsigned)std::min<size_t>(n, 1 << 20)); if (k <= 0) return false; p += k; n -= k; } return true; }
static bool manda(const void* d, size_t n) { const char* p = (const char*)d; while (n) { int k = wr(1, p, (unsigned)n); if (k <= 0) return false; p += k; n -= k; } return true; }
struct B { float x, y, w, h, s; };
int main(int n, char** a) { if (n < 3) return 2;
#ifdef _WIN32
    _setmode(0, _O_BINARY); _setmode(1, _O_BINARY);
#endif
    ncnn::Net net; net.opt.num_threads = n > 3 ? atoi(a[3]) : 2; net.opt.use_vulkan_compute = false; if (net.load_param(a[1]) || net.load_model(a[2])) return 6;
    int d[2]; std::vector<unsigned char> px; while (le(d, 8)) { int w = d[0], h = d[1]; if (w < 8 || h < 8 || w > 8192 || h > 8192) return 3; px.resize((size_t)w * h * 3); if (!le(px.data(), px.size())) return 0;
        // cabe inteira num quadro de lado maior 320, com lados múltiplos de 32
        float e = 320.f / std::max(w, h); int W = (int)ceilf(w * e / 32) * 32, H = (int)ceilf(h * e / 32) * 32; ncnn::Mat m(W, H, 3); m.fill(0.f); int uw = std::min(W, (int)(w * e)), uh = std::min(H, (int)(h * e));
        for (int c = 0; c < 3; c++) { ncnn::Mat q = m.channel(c); for (int y = 0; y < uh; y++) { float* o = q.row(y); float ya = y / e, yb = (y + 1) / e; int y0 = (int)ya, y1 = std::max(y0 + 1, std::min(h, (int)yb)); for (int x = 0; x < uw; x++) { int x0 = (int)(x / e), x1 = std::max(x0 + 1, std::min(w, (int)((x + 1) / e))); int s = 0, k = 0; for (int j = y0; j < y1 && j < h; j++) for (int i = x0; i < x1 && i < w; i++) { s += px[((size_t)j * w + i) * 3 + c]; k++; } o[x] = ((k ? s / (float)k : 0) - 127.f) / 128.f; } } }
        ncnn::Extractor x = net.create_extractor(); x.input("input", m); ncnn::Mat sc, bx; if (x.extract("scores", sc) || x.extract("boxes", bx)) return 7;
        static const float mi[4][3] = {{10, 16, 24}, {32, 48, 0}, {64, 96, 0}, {128, 192, 256}}; static const int st[4] = {8, 16, 32, 64}; std::vector<B> l; int i = 0;
        for (int k = 0; k < 4; k++) { int fw = (W + st[k] - 1) / st[k], fh = (H + st[k] - 1) / st[k]; for (int y = 0; y < fh; y++) for (int z = 0; z < fw; z++) for (int q = 0; q < 3; q++) { if (mi[k][q] == 0) continue; if (i >= sc.h) break; float s = sc.row(i)[1]; if (s > .62f) { const float* b = bx.row(i); float pw = mi[k][q] / W, ph = mi[k][q] / H, cx = (z + .5f) * st[k] / W, cy = (y + .5f) * st[k] / H; cx = std::min(1.f, cx) + b[0] * .1f * pw; cy = std::min(1.f, cy) + b[1] * .1f * ph; float bw = expf(b[2] * .2f) * pw * W, bh = expf(b[3] * .2f) * ph * H; l.push_back({(cx * W - bw / 2) / e, (cy * H - bh / 2) / e, bw / e, bh / e, s}); } i++; } }
        std::sort(l.begin(), l.end(), [](const B& p, const B& q) { return p.s > q.s; }); std::vector<B> r; for (auto& b : l) { bool fora = false; for (auto& q : r) { float iw = std::min(b.x + b.w, q.x + q.w) - std::max(b.x, q.x), ih = std::min(b.y + b.h, q.y + q.h) - std::max(b.y, q.y); if (iw > 0 && ih > 0 && iw * ih > .3f * std::min(b.w * b.h, q.w * q.h)) { fora = true; break; } } if (!fora && r.size() < 12) r.push_back(b); }
        int t = (int)r.size(); if (!manda(&t, 4) || (t && !manda(r.data(), t * sizeof(B)))) return 0; } return 0; }
