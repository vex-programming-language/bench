/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/image/SobelEdgeBench.vex (1M px Sobel).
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
    uint8_t *dst = (uint8_t *) calloc(n, 1);
    for (uint32_t y = 0u; y < h; y++) {
        uint32_t row = y * w;
        for (uint32_t x = 0u; x < w; x++) {
            src[row + x] = (uint8_t) (((x * 5u + y * 11u) ^ (x >> 2)) & 255u);
        }
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t y = 1u; y < h - 1u; y++) {
        uint32_t row = y * w;
        uint32_t up = row - w;
        uint32_t dn = row + w;
        for (uint32_t x = 1u; x < w - 1u; x++) {
            int32_t tl = src[up + x - 1u], tc = src[up + x], tr = src[up + x + 1u];
            int32_t ml = src[row + x - 1u], mr = src[row + x + 1u];
            int32_t bl = src[dn + x - 1u], bc = src[dn + x], br = src[dn + x + 1u];
            int32_t gx = (tr + 2 * mr + br) - (tl + 2 * ml + bl);
            int32_t gy = (bl + 2 * bc + br) - (tl + 2 * tc + tr);
            if (gx < 0) { gx = -gx; }
            if (gy < 0) { gy = -gy; }
            int32_t mag = gx + gy;
            if (mag > 255) { mag = 255; }
            dst[row + x] = (uint8_t) mag;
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
