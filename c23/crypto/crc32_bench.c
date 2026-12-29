/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/crypto/Crc32Bench.vex (1M bytes IEEE CRC-32).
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
    uint32_t table[256];
    for (uint32_t i = 0u; i < 256u; i++) {
        uint32_t c = i;
        for (uint32_t b = 0u; b < 8u; b++) {
            c = ((c & 1u) != 0u) ? ((c >> 1) ^ 0xEDB88320u) : (c >> 1);
        }
        table[i] = c;
    }
    for (uint32_t i = 0u; i < n; i++) {
        buf[i] = (uint8_t) ((i * 73u + 19u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t crc = 0xFFFFFFFFu;
    for (uint32_t i = 0u; i < n; i++) {
        crc = table[(crc ^ (uint32_t) buf[i]) & 255u] ^ (crc >> 8);
    }
    crc ^= 0xFFFFFFFFu;
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) crc);
    return 0;
}
