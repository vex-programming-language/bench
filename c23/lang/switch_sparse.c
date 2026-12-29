/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/SwitchSparseBench.vex (1M sparse switches).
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

int main(void)
{
    const uint32_t keys[16] = {
        0x0011u, 0x0037u, 0x0105u, 0x0409u, 0x0813u, 0x1027u, 0x2041u, 0x3119u,
        0x4444u, 0x6003u, 0x7777u, 0x9001u, 0x0002u, 0x1234u, 0x5555u, 0xAAAAu
    };
    uint64_t t0 = monotonic_nanos();
    uint64_t state = 0x9E3779B97F4A7C15ULL;
    uint64_t acc = 0;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t k = keys[(state >> 28) & 15ULL];
        switch (k) {
            case 0x0011u: acc += 11ULL; break;
            case 0x0037u: acc ^= 37ULL; break;
            case 0x0105u: acc += 105ULL; break;
            case 0x0409u: acc = acc * 3ULL + 9ULL; break;
            case 0x0813u: acc ^= (acc >> 4); break;
            case 0x1027u: acc += 27ULL; break;
            case 0x2041u: acc -= 41ULL; break;
            case 0x3119u: acc ^= 119ULL; break;
            case 0x4444u: acc += (uint64_t) i; break;
            case 0x6003u: acc = acc * 5ULL + 3ULL; break;
            case 0x7777u: acc ^= (uint64_t) i; break;
            case 0x9001u: acc += 9001ULL; break;
            default: acc += 1ULL; break;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
