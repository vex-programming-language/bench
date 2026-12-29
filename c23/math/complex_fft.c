/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/ComplexFftBench.vex (1,024,000 butterflies).
 */

#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    const uint32_t n = 1024u;
    double *re = (double *) malloc(n * sizeof(double));
    double *im = (double *) malloc(n * sizeof(double));
    double *tw_re = (double *) malloc(n * sizeof(double));
    double *tw_im = (double *) malloc(n * sizeof(double));

    for (uint32_t i = 0; i < n; i++) {
        double ang = -6.28318530717958647692 * (double) i / (double) n;
        tw_re[i] = cos(ang);
        tw_im[i] = sin(ang);
    }

    uint64_t t0 = monotonic_nanos();
    double acc = 0.0;
    for (uint32_t round = 0; round < 200u; round++) {
        double phase = (double) (round & 15u) * 0.05;
        for (uint32_t i = 0; i < n; i++) {
            re[i] = (double) ((i * 7u + round) & 63u) * 0.03125 - 1.0 + phase;
            im[i] = 0.0;
        }

        uint32_t j = 0;
        for (uint32_t i = 1u; i < n; i++) {
            uint32_t bit = n >> 1u;
            while ((j & bit) != 0u) {
                j ^= bit;
                bit >>= 1u;
            }
            j ^= bit;
            if (i < j) {
                double tr = re[i];
                re[i] = re[j];
                re[j] = tr;
                double ti = im[i];
                im[i] = im[j];
                im[j] = ti;
            }
        }

        uint32_t len = 2u;
        while (len <= n) {
            uint32_t half = len >> 1u;
            uint32_t step = n / len;
            for (uint32_t base = 0; base < n; base += len) {
                uint32_t tw_idx = 0;
                for (uint32_t k = 0; k < half; k++) {
                    uint32_t u_idx = base + k;
                    uint32_t v_idx = u_idx + half;
                    double wr = tw_re[tw_idx];
                    double wi = tw_im[tw_idx];
                    double vr = re[v_idx] * wr - im[v_idx] * wi;
                    double vi = re[v_idx] * wi + im[v_idx] * wr;
                    double ur = re[u_idx];
                    double ui = im[u_idx];
                    re[u_idx] = ur + vr;
                    im[u_idx] = ui + vi;
                    re[v_idx] = ur - vr;
                    im[v_idx] = ui - vi;
                    tw_idx += step;
                }
            }
            len <<= 1u;
        }
        acc += re[0] + re[17] + im[33] + re[511];
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(re);
    free(im);
    free(tw_re);
    free(tw_im);

    int64_t check = (int64_t) (acc * 100.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
