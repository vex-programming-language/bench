/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/AddBench.vex (1,000,000 ops).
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

__attribute__((noinline))
static int64_t run_add_bench(uint32_t count)
{
    int64_t isum = 0;
    double fsum = 0.0;
    for (uint32_t i = 0; i < count; i++) {
        isum += (int64_t) ((i * 3u + 1u) & 1023u);
        fsum += 0.125;
    }
    return isum + (int64_t) fsum;
}

int main(void)
{
    volatile uint32_t count = 1000000u;
    uint64_t t0 = monotonic_nanos();
    int64_t check = run_add_bench(count);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
