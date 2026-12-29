/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/PowBench.vex (1,000,000 pow ops).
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
    uint64_t t0 = monotonic_nanos();
    double acc = 0.0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        double base = 1.01 + (double) (i & 255u) * 0.01;
        double exp = 0.5 + (double) ((i >> 8u) & 255u) * 0.0078125;
        acc += pow(base, exp);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t check = (int64_t) (acc * 100.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
