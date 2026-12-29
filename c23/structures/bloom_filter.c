/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/BloomFilterBench.vex (1M ops).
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
    const uint32_t words = 16384u;
    const uint32_t inserts = 250000u;
    const uint32_t queries = 750000u;
    uint64_t *bits = (uint64_t *) calloc((size_t) words, sizeof(uint64_t));

    uint64_t t0 = monotonic_nanos();
    for (uint32_t i = 0u; i < inserts; i++) {
        uint64_t k = (uint64_t) i * 2654435761ULL + 17ULL;
        uint64_t h1 = (k ^ (k >> 30)) * 0xBF58476D1CE4E5B9ULL;
        uint64_t h2 = (h1 ^ (h1 >> 27)) * 0x94D049BB133111EBULL;
        uint64_t h3 = h2 ^ (h2 >> 31);
        bits[(h1 >> 6) & 16383ULL] |= 1ULL << (h1 & 63ULL);
        bits[(h2 >> 6) & 16383ULL] |= 1ULL << (h2 & 63ULL);
        bits[(h3 >> 6) & 16383ULL] |= 1ULL << (h3 & 63ULL);
    }

    uint64_t positives = 0;
    for (uint32_t i = 0u; i < queries; i++) {
        uint64_t k = (uint64_t) (i & 524287u) * 2654435761ULL + 17ULL;
        uint64_t h1 = (k ^ (k >> 30)) * 0xBF58476D1CE4E5B9ULL;
        uint64_t h2 = (h1 ^ (h1 >> 27)) * 0x94D049BB133111EBULL;
        uint64_t h3 = h2 ^ (h2 >> 31);
        uint64_t m1 = (bits[(h1 >> 6) & 16383ULL] >> (h1 & 63ULL)) & 1ULL;
        uint64_t m2 = (bits[(h2 >> 6) & 16383ULL] >> (h2 & 63ULL)) & 1ULL;
        uint64_t m3 = (bits[(h3 >> 6) & 16383ULL] >> (h3 & 63ULL)) & 1ULL;
        if ((m1 & m2 & m3) == 1ULL) {
            positives++;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t word_xor = 0;
    for (uint32_t i = 0u; i < words; i++) {
        word_xor ^= bits[i];
    }
    uint64_t check = word_xor ^ (positives * 1000003ULL);

    free(bits);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
