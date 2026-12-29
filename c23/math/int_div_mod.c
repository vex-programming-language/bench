/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/IntDivModBench.vex (1,000,000 u64 div+mod).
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
    uint64_t state = 88172645463325252ULL;
    uint64_t acc = 0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint64_t divisor = ((state >> 32u) & 65535ULL) + 3ULL;
        uint64_t q = state / divisor;
        uint64_t r = state % divisor;
        acc += (q ^ (r * 31ULL));
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
