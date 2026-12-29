/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/RecursionFibBench.vex (fib(28), 1.03M calls).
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
static uint64_t fib(uint32_t n)
{
    if (n <= 1u) {
        return (uint64_t) n;
    }
    return fib(n - 1u) + fib(n - 2u);
}

int main(void)
{
    uint32_t volatile n = 28u;
    uint64_t t0 = monotonic_nanos();
    uint64_t ans = fib(n);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) ans);
    return ans == 317811ULL ? 0 : 1;
}
