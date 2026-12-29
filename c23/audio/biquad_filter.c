/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/audio/BiquadFilterBench.vex (1M samples).
 */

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
    const uint32_t n = 1000000u;
    double *samples = (double *) malloc((size_t) n * sizeof(double));
    for (uint32_t i = 0u; i < n; i++) {
        int32_t v = (int32_t) (i & 31u) - 16;
        samples[i] = (double) v * 0.0625;
    }

    const double b0 = 0.0625, b1 = 0.125, b2 = 0.0625, a1 = -0.5, a2 = 0.25;
    uint64_t t0 = monotonic_nanos();
    double z1 = 0.0, z2 = 0.0, acc = 0.0;
    for (uint32_t i = 0u; i < n; i++) {
        double x = samples[i];
        double y = b0 * x + z1;
        z1 = b1 * x - a1 * y + z2;
        z2 = b2 * x - a2 * y;
        acc += y * y;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t check = (int64_t) (acc * 1024.0);
    free(samples);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
