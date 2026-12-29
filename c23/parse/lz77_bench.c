/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/Lz77Bench.vex (1M bytes LZ77 match finder).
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
    uint8_t *buf = (uint8_t *) malloc(n);
    uint32_t *head = (uint32_t *) calloc(4096u, sizeof(uint32_t));

    for (uint32_t i = 0; i < n; i++) {
        uint32_t block = i / 64u;
        uint32_t off = i & 63u;
        buf[i] = (uint8_t) (65u + ((off * 3u + (block & 7u)) & 31u));
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t matches = 0;
    uint64_t matched_bytes = 0;
    uint64_t literals = 0;
    uint32_t i = 0;
    while (i + 3u < n) {
        uint64_t h = ((((uint64_t) buf[i] << 8) ^ ((uint64_t) buf[i + 1u] << 4) ^ (uint64_t) buf[i + 2u]) * 2654435761ULL) >> 20;
        uint32_t slot = (uint32_t) (h & 4095ULL);
        uint32_t prev = head[slot];
        head[slot] = i;
        if (prev > 0u && i > prev && (i - prev) <= 4095u) {
            uint32_t m = 0;
            while (m < 18u && i + m < n && buf[prev + m] == buf[i + m]) {
                m++;
            }
            if (m >= 3u) {
                matches++;
                matched_bytes += (uint64_t) m;
                i += m;
            } else {
                literals++;
                i++;
            }
        } else {
            literals++;
            i++;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    free(head);
    uint64_t check = (matches * 1000003ULL) ^ (matched_bytes * 131ULL) ^ literals;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
