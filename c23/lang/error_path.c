/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/ErrorPathBench.vex (1M checked calls).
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
static int64_t checked_div(uint64_t x, uint64_t d)
{
    if (d == 0ULL) {
        return -1;
    }
    return (int64_t) ((x * 7ULL + 3ULL) / d);
}

int main(void)
{
    uint64_t t0 = monotonic_nanos();
    uint64_t ok_sum = 0;
    uint64_t err_count = 0;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        uint64_t d = (i % 10u == 0u) ? 0ULL : (uint64_t) ((i & 31u) + 1u);
        int64_t r = checked_div((uint64_t) i, d);
        if (r < 0) {
            err_count++;
        } else {
            ok_sum += (uint64_t) r;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t check = ok_sum ^ (err_count * 1000003ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
