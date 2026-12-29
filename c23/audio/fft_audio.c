/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/audio/FftAudioBench.vex (220x512 STFT).
 */

#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    const uint32_t n = 512u;
    const uint32_t frames = 220u;
    double win[512], pcm[512], re[512], im[512], tw_cos[512], tw_sin[512];
    uint32_t bitrev[512];

    const double two_pi = 6.283185307179586;
    for (uint32_t i = 0u; i < n; i++) {
        win[i] = 0.5 - 0.5 * cos(two_pi * (double) i / 512.0);
        pcm[i] = sin(two_pi * 7.0 * (double) i / 512.0)
            + 0.5 * cos(two_pi * 23.0 * (double) i / 512.0);
        uint32_t r = 0u, x = i;
        for (uint32_t b = 0u; b < 9u; b++) {
            r = (r << 1) | (x & 1u);
            x >>= 1;
        }
        bitrev[i] = r;
        tw_cos[i] = cos(-two_pi * (double) i / 512.0);
        tw_sin[i] = sin(-two_pi * (double) i / 512.0);
    }

    uint64_t t0 = monotonic_nanos();
    double total_energy = 0.0;
    for (uint32_t f = 0u; f < frames; f++) {
        double gain = 1.0 + (double) (f & 7u) * 0.0625;
        for (uint32_t i = 0u; i < n; i++) {
            uint32_t rev = bitrev[i];
            re[rev] = pcm[i] * win[i] * gain;
            im[rev] = 0.0;
        }
        for (uint32_t len = 2u; len <= n; len <<= 1) {
            uint32_t half = len >> 1;
            uint32_t step = n / len;
            for (uint32_t base = 0u; base < n; base += len) {
                for (uint32_t j = 0u; j < half; j++) {
                    uint32_t tw = j * step;
                    uint32_t i0 = base + j;
                    uint32_t i1 = i0 + half;
                    double wr = tw_cos[tw], wi = tw_sin[tw];
                    double tr = wr * re[i1] - wi * im[i1];
                    double ti = wr * im[i1] + wi * re[i1];
                    double ur = re[i0], ui = im[i0];
                    re[i0] = ur + tr; im[i0] = ui + ti;
                    re[i1] = ur - tr; im[i1] = ui - ti;
                }
            }
        }
        for (uint32_t k = 0u; k < 256u; k++) {
            total_energy += re[k] * re[k] + im[k] * im[k];
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t check = (int64_t) (total_energy * 0.25);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
