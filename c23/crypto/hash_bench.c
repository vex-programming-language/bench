/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/crypto/HashBench.vex (1,000,000 ChaCha20 QR).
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

static inline uint32_t rotl32(uint32_t x, uint32_t bits)
{
    return (x << bits) | (x >> (32u - bits));
}

__attribute__((noinline))
static uint64_t run_arx(uint32_t rounds)
{
    uint32_t a = 1634760805u;
    uint32_t b = 857760878u;
    uint32_t c = 2036477234u;
    uint32_t d = 1797285236u;

    for (uint32_t i = 0; i < rounds; i++) {
        a = a + b;
        d = rotl32(d ^ a, 16u);
        c = c + d;
        b = rotl32(b ^ c, 12u);
        a = a + b;
        d = rotl32(d ^ a, 8u);
        c = c + d;
        b = rotl32(b ^ c, 7u);
        a ^= i;
    }
    return ((uint64_t) (a ^ b) << 32) | (uint64_t) (c ^ d);
}

int main(void)
{
    volatile uint32_t rounds = 1000000u;
    uint64_t t0 = monotonic_nanos();
    uint64_t check = run_arx(rounds);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
