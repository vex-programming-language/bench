/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/ClosureCallBench.vex (1M indirect calls).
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

typedef uint64_t (*MixFn)(uint64_t, uint64_t);

__attribute__((noinline)) static uint64_t fn0(uint64_t acc, uint64_t x) { return acc + x * 5ULL + 3ULL; }
__attribute__((noinline)) static uint64_t fn1(uint64_t acc, uint64_t x) { return acc ^ (x * 7ULL + 19ULL); }
__attribute__((noinline)) static uint64_t fn2(uint64_t acc, uint64_t x) { return acc * 5ULL + (x >> 1); }
__attribute__((noinline)) static uint64_t fn3(uint64_t acc, uint64_t x) { return (acc ^ (acc >> 7)) + x; }

int main(void)
{
    MixFn volatile fns[4] = { fn0, fn1, fn2, fn3 };
    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 17ULL;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        MixFn cb = fns[i & 3u];
        acc = cb(acc, (uint64_t) i);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
