/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/BitOpsBench.vex (1,000,000 bit ops).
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

static uint64_t popcnt64(uint64_t x)
{
    uint64_t v = x - ((x >> 1) & 0x5555555555555555ULL);
    v = (v & 0x3333333333333333ULL) + ((v >> 2) & 0x3333333333333333ULL);
    v = (v + (v >> 4)) & 0x0F0F0F0F0F0F0F0FULL;
    return (v * 0x0101010101010101ULL) >> 56;
}

static uint64_t bswap64(uint64_t x)
{
    uint64_t v = ((x & 0x00FF00FF00FF00FFULL) << 8) | ((x >> 8) & 0x00FF00FF00FF00FFULL);
    v = ((v & 0x0000FFFF0000FFFFULL) << 16) | ((v >> 16) & 0x0000FFFF0000FFFFULL);
    return (v << 32) | (v >> 32);
}

static uint64_t clz64(uint64_t x)
{
    uint64_t n = 0;
    uint64_t v = x;
    if ((v >> 32) == 0) {
        n += 32;
        v <<= 32;
    }
    if ((v >> 48) == 0) {
        n += 16;
        v <<= 16;
    }
    if ((v >> 56) == 0) {
        n += 8;
        v <<= 8;
    }
    if ((v >> 60) == 0) {
        n += 4;
        v <<= 4;
    }
    if ((v >> 62) == 0) {
        n += 2;
        v <<= 2;
    }
    if ((v >> 63) == 0) {
        n += 1;
    }
    return n;
}

static uint64_t ctz64(uint64_t x)
{
    uint64_t lowbit = x & (0ULL - x);
    return popcnt64(lowbit - 1ULL);
}

int main(void)
{
    uint64_t t0 = monotonic_nanos();
    uint64_t x = 0x9E3779B97F4A7C15ULL;
    uint64_t acc = 0;
    for (uint32_t i = 0; i < 250000u; i++) {
        x = x * 6364136223846793005ULL + 1442695040888963407ULL;
        uint64_t nz = x | 1ULL;
        uint64_t p = popcnt64(nz);
        uint64_t b = bswap64(nz);
        uint64_t lz = clz64(nz);
        uint64_t tz = ctz64(nz);
        acc += (b ^ ((p << 12) + (lz << 6) + tz));
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
