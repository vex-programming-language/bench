/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/FmaBench.vex (1,000,000 FMA steps).
 */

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
    double s0 = 1.0;
    double s1 = 1.25;
    double s2 = 1.5;
    double s3 = 1.75;
    for (uint32_t i = 0; i < 250000u; i++) {
        double x = (double) (i & 1023u) * 0.0009765625;
        s0 = s0 * 0.999999 + x * 0.5;
        s1 = s1 * 0.999998 + x * 0.75;
        s2 = s2 * 0.999997 + x * 0.25;
        s3 = s3 * 0.999996 + x * 0.125;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t check = (int64_t) ((s0 + s1 + s2 + s3) * 100.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
