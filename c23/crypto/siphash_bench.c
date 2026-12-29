/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/crypto/SipHashBench.vex (1M u64 SipHash-2-4).
 */

#include <stdint.h>
#include <stdio.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static inline uint64_t rotl64(uint64_t x, uint32_t r)
{
    return (x << r) | (x >> (64u - r));
}

int main(void)
{
    const uint32_t n = 1000000u;
    const uint64_t k0 = 0x0706050403020100ULL;
    const uint64_t k1 = 0x0F0E0D0C0B0A0908ULL;

    uint64_t t0 = monotonic_nanos();
    uint64_t v0 = k0 ^ 0x736F6D6570736575ULL;
    uint64_t v1 = k1 ^ 0x646F72616E646F6DULL;
    uint64_t v2 = k0 ^ 0x6C7967656E657261ULL;
    uint64_t v3 = k1 ^ 0x7465646279746573ULL;

    for (uint32_t i = 0u; i < n; i++) {
        uint64_t m = (uint64_t) i * 0x9E3779B97F4A7C15ULL + 0x517CC1B727220A95ULL;
        v3 ^= m;
        for (uint32_t r = 0u; r < 2u; r++) {
            v0 += v1; v1 = rotl64(v1, 13u); v1 ^= v0; v0 = rotl64(v0, 32u);
            v2 += v3; v3 = rotl64(v3, 16u); v3 ^= v2;
            v0 += v3; v3 = rotl64(v3, 21u); v3 ^= v0;
            v2 += v1; v1 = rotl64(v1, 17u); v1 ^= v2; v2 = rotl64(v2, 32u);
        }
        v0 ^= m;
    }

    v2 ^= 0xFFULL;
    for (uint32_t r = 0u; r < 4u; r++) {
        v0 += v1; v1 = rotl64(v1, 13u); v1 ^= v0; v0 = rotl64(v0, 32u);
        v2 += v3; v3 = rotl64(v3, 16u); v3 ^= v2;
        v0 += v3; v3 = rotl64(v3, 21u); v3 ^= v0;
        v2 += v1; v1 = rotl64(v1, 17u); v1 ^= v2; v2 = rotl64(v2, 32u);
    }
    uint64_t tag = v0 ^ v1 ^ v2 ^ v3;
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) tag);
    return 0;
}
