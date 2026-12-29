/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/image/ImageBlendBench.vex (1,000,000 pixels).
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
static uint64_t blend_pixels(const uint32_t *fg, const uint32_t *bg, uint32_t *out, uint32_t n)
{
    uint64_t luma_sum = 0;
    for (uint32_t i = 0; i < n; i++) {
        uint32_t f = fg[i];
        uint32_t b = bg[i];
        uint32_t a = (f >> 24) & 255u;
        uint32_t inv_a = 255u - a;
        uint32_t fr = f & 255u;
        uint32_t fg_c = (f >> 8) & 255u;
        uint32_t fb = (f >> 16) & 255u;
        uint32_t br = b & 255u;
        uint32_t bg_c = (b >> 8) & 255u;
        uint32_t bb = (b >> 16) & 255u;
        uint32_t r = (fr * a + br * inv_a) >> 8;
        uint32_t g = (fg_c * a + bg_c * inv_a) >> 8;
        uint32_t bl = (fb * a + bb * inv_a) >> 8;
        out[i] = r | (g << 8) | (bl << 16) | (255u << 24);
        luma_sum += (uint64_t) ((r * 77u + g * 150u + bl * 29u) >> 8);
    }
    return luma_sum;
}

int main(void)
{
    const uint32_t n = 1000000u;
    uint32_t *fg = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    uint32_t *bg = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    uint32_t *out = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    if (!fg || !bg || !out) {
        return 1;
    }
    for (uint32_t i = 0; i < n; i++) {
        uint32_t r = (i * 5u) & 255u;
        uint32_t g = (i * 11u + 17u) & 255u;
        uint32_t bl = (i * 19u + 31u) & 255u;
        uint32_t a = (i * 7u + 64u) & 255u;
        fg[i] = r | (g << 8) | (bl << 16) | (a << 24);
        bg[i] = ((255u - r) & 255u) | (((255u - g) & 255u) << 8) | (((255u - bl) & 255u) << 16) | (255u << 24);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t check = blend_pixels(fg, bg, out, n);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    free(fg);
    free(bg);
    free(out);
    return 0;
}
