/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/Base64Bench.vex (999,999B encode+decode).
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
    const uint32_t n = 999999u;
    const uint32_t enc_len = (n / 3u) * 4u;
    uint8_t *raw = (uint8_t *) malloc(n);
    uint8_t *enc = (uint8_t *) malloc(enc_len);
    uint8_t *dec = (uint8_t *) malloc(n);
    uint8_t lut[64];
    uint8_t rev[256];

    for (uint32_t i = 0; i < 26u; i++) {
        lut[i] = (uint8_t) (65u + i);
        lut[26u + i] = (uint8_t) (97u + i);
    }
    for (uint32_t i = 0; i < 10u; i++) {
        lut[52u + i] = (uint8_t) (48u + i);
    }
    lut[62] = 43u;
    lut[63] = 47u;
    for (uint32_t i = 0; i < 256u; i++) {
        rev[i] = 0;
    }
    for (uint32_t i = 0; i < 64u; i++) {
        rev[lut[i]] = (uint8_t) i;
    }
    for (uint32_t i = 0; i < n; i++) {
        raw[i] = (uint8_t) ((i * 53u + 17u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t r = 0, w = 0; r + 2u < n; r += 3u, w += 4u) {
        uint32_t v = ((uint32_t) raw[r] << 16) | ((uint32_t) raw[r + 1u] << 8) | (uint32_t) raw[r + 2u];
        enc[w] = lut[(v >> 18) & 63u];
        enc[w + 1u] = lut[(v >> 12) & 63u];
        enc[w + 2u] = lut[(v >> 6) & 63u];
        enc[w + 3u] = lut[v & 63u];
    }
    for (uint32_t r = 0, w = 0; r + 3u < enc_len; r += 4u, w += 3u) {
        uint32_t v = ((uint32_t) rev[enc[r]] << 18)
            | ((uint32_t) rev[enc[r + 1u]] << 12)
            | ((uint32_t) rev[enc[r + 2u]] << 6)
            | (uint32_t) rev[enc[r + 3u]];
        dec[w] = (uint8_t) ((v >> 16) & 255u);
        dec[w + 1u] = (uint8_t) ((v >> 8) & 255u);
        dec[w + 2u] = (uint8_t) (v & 255u);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t acc = 0;
    for (uint32_t i = 0; i < n; i++) {
        acc += (uint64_t) dec[i];
    }
    for (uint32_t i = 0; i < enc_len; i++) {
        acc ^= ((uint64_t) enc[i] << (i & 31u));
    }

    free(raw);
    free(enc);
    free(dec);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
