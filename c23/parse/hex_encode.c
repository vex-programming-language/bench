/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/HexEncodeBench.vex (1M bytes hex encode+decode).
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
    const uint32_t hex_len = n * 2u;
    uint8_t *raw = (uint8_t *) malloc(n);
    uint8_t *hex = (uint8_t *) malloc(hex_len);
    uint8_t *dec = (uint8_t *) malloc(n);
    uint8_t lut[16];
    uint8_t rev[256];

    for (uint32_t i = 0; i < 10u; i++) {
        lut[i] = (uint8_t) (48u + i);
    }
    for (uint32_t i = 0; i < 6u; i++) {
        lut[10u + i] = (uint8_t) (97u + i);
    }
    for (uint32_t i = 0; i < 256u; i++) {
        rev[i] = 0;
    }
    for (uint32_t i = 0; i < 16u; i++) {
        rev[lut[i]] = (uint8_t) i;
    }
    for (uint32_t i = 0; i < n; i++) {
        raw[i] = (uint8_t) ((i * 73u + 29u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t i = 0; i < n; i++) {
        uint32_t b = (uint32_t) raw[i];
        uint32_t o = i * 2u;
        hex[o] = lut[(b >> 4) & 15u];
        hex[o + 1u] = lut[b & 15u];
    }
    for (uint32_t i = 0; i < n; i++) {
        uint32_t o = i * 2u;
        uint32_t hi = (uint32_t) rev[hex[o]];
        uint32_t lo = (uint32_t) rev[hex[o + 1u]];
        dec[i] = (uint8_t) ((hi << 4) | lo);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = 0;
    for (uint32_t i = 0; i < n; i++) {
        acc += (uint64_t) dec[i];
    }
    for (uint32_t i = 0; i < hex_len; i++) {
        acc ^= ((uint64_t) hex[i] << (i & 31u));
    }

    free(raw);
    free(hex);
    free(dec);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
