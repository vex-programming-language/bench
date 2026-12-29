/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/buffer/BufferBench.vex (1,000,000 bytes).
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
static uint64_t transform_and_hash(const uint8_t *src, uint8_t *dst, uint32_t n)
{
    for (uint32_t i = 0; i < n; i++) {
        dst[i] = (uint8_t) ((((uint32_t) src[i]) ^ (i & 255u)) + 1u);
    }
    uint64_t acc = 0;
    for (uint32_t i = 0; i < n; i++) {
        acc = acc * 31ULL + (uint64_t) dst[i];
    }
    return acc;
}

int main(void)
{
    const uint32_t n = 1000000u;
    uint8_t *src = (uint8_t *) malloc(n);
    uint8_t *dst = (uint8_t *) malloc(n);
    if (!src || !dst) {
        return 1;
    }
    for (uint32_t i = 0; i < n; i++) {
        src[i] = (uint8_t) ((i * 13u + 7u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t check = transform_and_hash(src, dst, n);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    free(src);
    free(dst);
    return 0;
}
