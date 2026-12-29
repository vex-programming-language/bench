/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/BoundsCheckBench.vex (1M loads).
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

__attribute__((noinline))
static uint64_t sum_bounded(const uint64_t *arr, uint32_t n)
{
    uint64_t acc = 0;
    for (uint32_t i = 0u; i < n; i++) {
        acc += arr[i];
    }
    return acc;
}

int main(void)
{
    const uint32_t n = 500000u;
    uint64_t *buf = (uint64_t *) malloc((size_t) n * sizeof(uint64_t));
    for (uint32_t i = 0u; i < n; i++) {
        buf[i] = (uint64_t) i * 13ULL + 7ULL;
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t checked_sum = sum_bounded(buf, n);
    uint64_t bounded_sum = sum_bounded(buf, n);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) (checked_sum + bounded_sum));
    return 0;
}
