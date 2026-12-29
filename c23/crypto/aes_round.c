/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/crypto/AesRoundBench.vex (1M bytes AES-128).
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

static inline uint32_t xtime(uint32_t a)
{
    uint32_t hi = (a >> 7) & 1u;
    return ((a << 1) ^ (hi * 0x1Bu)) & 255u;
}

static inline uint32_t rotl8(uint32_t x, uint32_t r)
{
    return ((x << r) | (x >> (8u - r))) & 255u;
}

int main(void)
{
    const uint32_t blocks = 62500u;
    uint8_t sbox[256];
    uint8_t st[16];
    uint8_t tmp[16];
    uint8_t rk[16];

    sbox[0] = 0x63u;
    uint32_t p = 1u;
    uint32_t q = 1u;
    for (uint32_t step = 0u; step < 255u; step++) {
        p = (p ^ xtime(p)) & 255u;
        q = (q ^ (q << 1)) & 255u;
        q = (q ^ (q << 2)) & 255u;
        q = (q ^ (q << 4)) & 255u;
        if ((q & 0x80u) != 0u) { q = (q ^ 0x09u) & 255u; }
        uint32_t xf = q ^ rotl8(q, 1u) ^ rotl8(q, 2u) ^ rotl8(q, 3u) ^ rotl8(q, 4u);
        sbox[p & 255u] = (uint8_t) ((xf ^ 0x63u) & 255u);
    }
    for (uint32_t i = 0u; i < 16u; i++) {
        st[i] = (uint8_t) ((i * 17u + 3u) & 255u);
        rk[i] = (uint8_t) ((i * 29u + 11u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    for (uint32_t blk = 0u; blk < blocks; blk++) {
        st[0] = (uint8_t) (((uint32_t) st[0] ^ (blk & 255u)) & 255u);
        for (uint32_t rnd = 0u; rnd < 10u; rnd++) {
            for (uint32_t i = 0u; i < 16u; i++) {
                tmp[i] = sbox[st[i]];
            }
            st[0] = tmp[0]; st[1] = tmp[5]; st[2] = tmp[10]; st[3] = tmp[15];
            st[4] = tmp[4]; st[5] = tmp[9]; st[6] = tmp[14]; st[7] = tmp[3];
            st[8] = tmp[8]; st[9] = tmp[13]; st[10] = tmp[2]; st[11] = tmp[7];
            st[12] = tmp[12]; st[13] = tmp[1]; st[14] = tmp[6]; st[15] = tmp[11];

            if (rnd < 9u) {
                for (uint32_t col = 0u; col < 4u; col++) {
                    uint32_t c = col * 4u;
                    uint32_t a0 = st[c], a1 = st[c + 1u], a2 = st[c + 2u], a3 = st[c + 3u];
                    uint32_t t = a0 ^ a1 ^ a2 ^ a3;
                    st[c] = (uint8_t) ((a0 ^ t ^ xtime(a0 ^ a1)) & 255u);
                    st[c + 1u] = (uint8_t) ((a1 ^ t ^ xtime(a1 ^ a2)) & 255u);
                    st[c + 2u] = (uint8_t) ((a2 ^ t ^ xtime(a2 ^ a3)) & 255u);
                    st[c + 3u] = (uint8_t) ((a3 ^ t ^ xtime(a3 ^ a0)) & 255u);
                }
            }
            for (uint32_t i = 0u; i < 16u; i++) {
                st[i] = (uint8_t) (((uint32_t) st[i] ^ (uint32_t) rk[i] ^ rnd) & 255u);
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t check = 0;
    for (uint32_t i = 0u; i < 16u; i++) {
        check = (check * 257ULL) ^ (uint64_t) st[i];
    }
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
