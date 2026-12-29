/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/buffer/UnalignedReadBench.vex (1M unaligned u64 loads).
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
    const uint32_t n = 1000000u;
    const uint32_t total = n + 8u;
    uint8_t *buf = (uint8_t *) malloc(total);
    for (uint32_t i = 0; i < total; i++) {
        buf[i] = (uint8_t) ((i * 37u + 13u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t i = 0; i < n; i++) {
        uint64_t w = (uint64_t) buf[i]
            | ((uint64_t) buf[i + 1u] << 8)
            | ((uint64_t) buf[i + 2u] << 16)
            | ((uint64_t) buf[i + 3u] << 24)
            | ((uint64_t) buf[i + 4u] << 32)
            | ((uint64_t) buf[i + 5u] << 40)
            | ((uint64_t) buf[i + 6u] << 48)
            | ((uint64_t) buf[i + 7u] << 56);
        acc ^= (w + (uint64_t) i);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
