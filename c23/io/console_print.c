/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/io/ConsolePrintBench.vex (1,000,000 prints).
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
    for (uint32_t i = 0; i < 1000000u; i++) {
        fputs("x", stdout);
    }
    fflush(stdout);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("\n%llu\n1000000\n", (unsigned long long) elapsed_ns);
    return 0;
}
