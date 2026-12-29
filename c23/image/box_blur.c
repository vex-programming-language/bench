/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/image/BoxBlurBench.vex (1M px 3x3 box blur).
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
    const uint32_t w = 1000u, h = 1000u, n = w * h;
    uint8_t *src = (uint8_t *) malloc(n);
    uint8_t *dst = (uint8_t *) malloc(n);
    for (uint32_t i = 0u; i < n; i++) {
        src[i] = (uint8_t) ((i * 73u + 19u) & 255u);
        dst[i] = src[i];
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t y = 1u; y < h - 1u; y++) {
        uint32_t row = y * w;
        uint32_t up = row - w;
        uint32_t dn = row + w;
        for (uint32_t x = 1u; x < w - 1u; x++) {
            uint32_t sum = (uint32_t) src[up + x - 1u] + (uint32_t) src[up + x] + (uint32_t) src[up + x + 1u]
                + (uint32_t) src[row + x - 1u] + (uint32_t) src[row + x] + (uint32_t) src[row + x + 1u]
                + (uint32_t) src[dn + x - 1u] + (uint32_t) src[dn + x] + (uint32_t) src[dn + x + 1u];
            dst[row + x] = (uint8_t) (sum / 9u);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = 0;
    for (uint32_t i = 0u; i < n; i++) {
        acc += (uint64_t) dst[i] * (uint64_t) ((i & 255u) + 1u);
    }

    free(src);
    free(dst);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
