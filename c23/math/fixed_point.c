/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/FixedPointBench.vex (1,000,000 Q16.16 ops).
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
    int64_t y = 65536;
    int64_t coeff = 62259;
    int64_t acc = 0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        int64_t sample = ((int64_t) ((i * 29u + 11u) & 1023u) - 512) * 128;
        y = ((y * coeff) >> 16) + ((sample * 3277) >> 16);
        if (y > 1048576) {
            y = 1048576;
        }
        if (y < -1048576) {
            y = -1048576;
        }
        acc += y;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) acc);
    return 0;
}
