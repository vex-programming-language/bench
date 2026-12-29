/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/StatsBench.vex (1,000,000 samples).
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
static int64_t run_stats_bench(uint32_t count)
{
    double mean = 0.0;
    double m2 = 0.0;
    double min_val = 1000000.0;
    double max_val = -1000000.0;
    for (uint32_t i = 0; i < count; i++) {
        double x = (double) ((i * 17u + 5u) & 1023u) * 0.25;
        if (x < min_val) {
            min_val = x;
        }
        if (x > max_val) {
            max_val = x;
        }
        double delta = x - mean;
        mean = mean + delta / (double) (i + 1u);
        double delta2 = x - mean;
        m2 = m2 + delta * delta2;
    }
    return (int64_t) (mean * 100.0) + (int64_t) (m2 / 10000.0) +
           (int64_t) (min_val * 100.0) + (int64_t) (max_val * 100.0);
}

int main(void)
{
    volatile uint32_t count = 1000000u;
    uint64_t t0 = monotonic_nanos();
    int64_t check = run_stats_bench(count);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
