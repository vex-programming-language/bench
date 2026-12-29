/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/buffer/MemcpyStrideBench.vex (1M strided copies).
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

int main(void)
{
    const uint32_t n = 2097152u;
    const uint32_t mask = n - 1u;
    uint64_t *src = (uint64_t *) malloc(n * sizeof(uint64_t));
    uint64_t *dst = (uint64_t *) malloc(n * sizeof(uint64_t));
    for (uint32_t i = 0; i < n; i++) {
        src[i] = (uint64_t) i * 2654435761ULL + 7ULL;
        dst[i] = 0;
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t idx = 0;
    uint64_t acc = 0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        uint64_t v = src[idx];
        dst[idx] = v ^ (uint64_t) i;
        acc += dst[idx];
        idx = (idx + 17u) & mask;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(src);
    free(dst);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
