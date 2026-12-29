/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/image/RgbToGrayBench.vex (1M RGB24 -> gray).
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
    uint8_t *rgb = (uint8_t *) malloc((size_t) n * 3u);
    uint8_t *gray = (uint8_t *) malloc(n);
    for (uint32_t i = 0u; i < n; i++) {
        uint32_t p = i * 3u;
        rgb[p] = (uint8_t) ((i * 13u + 7u) & 255u);
        rgb[p + 1u] = (uint8_t) ((i * 29u + 41u) & 255u);
        rgb[p + 2u] = (uint8_t) ((i * 53u + 97u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t i = 0u; i < n; i++) {
        uint32_t p = i * 3u;
        uint32_t r = rgb[p], g = rgb[p + 1u], b = rgb[p + 2u];
        gray[i] = (uint8_t) ((77u * r + 150u * g + 29u * b) >> 8);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = 0;
    for (uint32_t i = 0u; i < n; i++) {
        acc += (uint64_t) gray[i] * (uint64_t) ((i & 255u) + 1u);
    }

    free(rgb);
    free(gray);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
