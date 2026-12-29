/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/image/BilinearScaleBench.vex (1M px scale).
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
    const uint32_t sw = 512u, sh = 512u, sn = sw * sh;
    const uint32_t dw = 1000u, dh = 1000u, dn = dw * dh;
    uint8_t *src = (uint8_t *) malloc(sn);
    uint8_t *dst = (uint8_t *) malloc(dn);
    for (uint32_t y = 0u; y < sh; y++) {
        uint32_t row = y * sw;
        for (uint32_t x = 0u; x < sw; x++) {
            src[row + x] = (uint8_t) ((x * 3u + y * 7u) & 255u);
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t step_x = ((sw - 1u) << 8) / dw;
    uint32_t step_y = ((sh - 1u) << 8) / dh;
    for (uint32_t dy = 0u; dy < dh; dy++) {
        uint32_t sy_fixed = dy * step_y;
        uint32_t sy = sy_fixed >> 8;
        uint32_t fy = sy_fixed & 255u;
        uint32_t iy = 256u - fy;
        uint32_t r0 = sy * sw;
        uint32_t r1 = (sy + 1u) * sw;
        uint32_t out_row = dy * dw;
        for (uint32_t dx = 0u; dx < dw; dx++) {
            uint32_t sx_fixed = dx * step_x;
            uint32_t sx = sx_fixed >> 8;
            uint32_t fx = sx_fixed & 255u;
            uint32_t ix = 256u - fx;
            uint32_t p00 = src[r0 + sx], p10 = src[r0 + sx + 1u];
            uint32_t p01 = src[r1 + sx], p11 = src[r1 + sx + 1u];
            uint32_t top = p00 * ix + p10 * fx;
            uint32_t bot = p01 * ix + p11 * fx;
            dst[out_row + dx] = (uint8_t) ((top * iy + bot * fy) >> 16);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = 0;
    for (uint32_t i = 0u; i < dn; i++) {
        acc += (uint64_t) dst[i] * (uint64_t) ((i & 255u) + 1u);
    }

    free(src);
    free(dst);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
