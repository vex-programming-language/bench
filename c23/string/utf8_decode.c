/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/string/Utf8DecodeBench.vex (1M UTF-8 bytes).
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
    for (uint32_t p = 0; p + 10u <= n; p += 10u) {
        buf[p] = 65u;
        buf[p + 1u] = 0xC3u;
        buf[p + 2u] = 0xA9u;
        buf[p + 3u] = 0xE2u;
        buf[p + 4u] = 0x82u;
        buf[p + 5u] = 0xACu;
        buf[p + 6u] = 0xF0u;
        buf[p + 7u] = 0x9Fu;
        buf[p + 8u] = 0x98u;
        buf[p + 9u] = 0x80u;
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t cp_sum = 0;
    uint64_t count = 0;
    uint32_t i = 0;
    while (i < n) {
        uint64_t b0 = (uint64_t) buf[i];
        if (b0 < 0x80ULL) {
            cp_sum += b0;
            i += 1u;
        } else if ((b0 & 0xE0ULL) == 0xC0ULL && i + 1u < n) {
            uint64_t cp = ((b0 & 0x1FULL) << 6) | ((uint64_t) buf[i + 1u] & 0x3FULL);
            cp_sum += cp;
            i += 2u;
        } else if ((b0 & 0xF0ULL) == 0xE0ULL && i + 2u < n) {
            uint64_t cp = ((b0 & 0x0FULL) << 12)
                | (((uint64_t) buf[i + 1u] & 0x3FULL) << 6)
                | ((uint64_t) buf[i + 2u] & 0x3FULL);
            cp_sum += cp;
            i += 3u;
        } else if ((b0 & 0xF8ULL) == 0xF0ULL && i + 3u < n) {
            uint64_t cp = ((b0 & 0x07ULL) << 18)
                | (((uint64_t) buf[i + 1u] & 0x3FULL) << 12)
                | (((uint64_t) buf[i + 2u] & 0x3FULL) << 6)
                | ((uint64_t) buf[i + 3u] & 0x3FULL);
            cp_sum += cp;
            i += 4u;
        } else {
            i += 1u;
        }
        count++;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    uint64_t check = cp_sum ^ (count * 131ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
