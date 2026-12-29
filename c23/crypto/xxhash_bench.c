/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/crypto/XxHashBench.vex (1M u64 XXH64).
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

static inline uint64_t rotl64(uint64_t x, uint32_t r)
{
    return (x << r) | (x >> (64u - r));
}

int main(void)
{
    const uint32_t n = 1000000u;
    uint64_t *words = (uint64_t *) malloc((size_t) n * sizeof(uint64_t));
    for (uint32_t i = 0u; i < n; i++) {
        words[i] = (uint64_t) i * 0x9E3779B185EBCA87ULL + 0xC2B2AE3D27D4EB4FULL;
    }

    const uint64_t p1 = 0x9E3779B185EBCA87ULL;
    const uint64_t p2 = 0xC2B2AE3D27D4EB4FULL;
    const uint64_t p3 = 0x165667B19E3779F9ULL;
    const uint64_t p4 = 0x85EBCA77C2B2AE63ULL;
    const uint64_t seed = 0x123456789ABCDEF0ULL;

    uint64_t t0 = monotonic_nanos();
    uint64_t v1 = seed + p1 + p2;
    uint64_t v2 = seed + p2;
    uint64_t v3 = seed;
    uint64_t v4 = seed - p1;

    for (uint32_t i = 0u; i + 3u < n; i += 4u) {
        v1 = rotl64(v1 + words[i] * p2, 31u) * p1;
        v2 = rotl64(v2 + words[i + 1u] * p2, 31u) * p1;
        v3 = rotl64(v3 + words[i + 2u] * p2, 31u) * p1;
        v4 = rotl64(v4 + words[i + 3u] * p2, 31u) * p1;
    }

    uint64_t h = rotl64(v1, 1u) + rotl64(v2, 7u) + rotl64(v3, 12u) + rotl64(v4, 18u);
    h = (h ^ (rotl64(v1 * p2, 31u) * p1)) * p1 + p4;
    h = (h ^ (rotl64(v2 * p2, 31u) * p1)) * p1 + p4;
    h = (h ^ (rotl64(v3 * p2, 31u) * p1)) * p1 + p4;
    h = (h ^ (rotl64(v4 * p2, 31u) * p1)) * p1 + p4;
    h += (uint64_t) n * 8ULL;
    h = (h ^ (h >> 33)) * p2;
    h = (h ^ (h >> 29)) * p3;
    h ^= h >> 32;
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(words);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) h);
    return 0;
}
