/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/RleCompressBench.vex (1M bytes RLE).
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
    const uint32_t max_comp = n * 2u;
    uint8_t *src = (uint8_t *) malloc(n);
    uint8_t *comp = (uint8_t *) malloc(max_comp);
    uint8_t *dst = (uint8_t *) malloc(n);

    uint32_t pos = 0;
    uint32_t seed = 1;
    while (pos < n) {
        uint32_t run_len = (seed % 12u) + 1u;
        uint8_t val = (uint8_t) ((seed * 37u) & 255u);
        for (uint32_t k = 0; k < run_len && pos < n; k++) {
            src[pos++] = val;
        }
        seed++;
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t i = 0;
    uint32_t c_len = 0;
    while (i < n) {
        uint8_t val = src[i];
        uint32_t run = 1u;
        while (i + run < n && run < 255u && src[i + run] == val) {
            run++;
        }
        comp[c_len] = (uint8_t) run;
        comp[c_len + 1u] = val;
        c_len += 2u;
        i += run;
    }

    uint32_t d_pos = 0;
    for (uint32_t c_pos = 0; c_pos + 1u < c_len; c_pos += 2u) {
        uint32_t run = (uint32_t) comp[c_pos];
        uint8_t val = comp[c_pos + 1u];
        for (uint32_t k = 0; k < run && d_pos < n; k++) {
            dst[d_pos++] = val;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = (uint64_t) c_len * 1000003ULL + (uint64_t) d_pos;
    for (uint32_t k = 0; k < n; k++) {
        acc += (uint64_t) dst[k];
    }

    free(src);
    free(comp);
    free(dst);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
