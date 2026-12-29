/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/time/TimeBench.vex.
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
    uint64_t prev = t0;
    uint64_t monotonic_count = 0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        uint64_t cur = monotonic_nanos();
        if (cur >= prev) {
            monotonic_count += 1ULL;
        }
        prev = cur;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) monotonic_count);
    return monotonic_count == 1000000ULL ? 0 : 1;
}
