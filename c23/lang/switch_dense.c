/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/SwitchDenseBench.vex (1M dense switches).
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
    uint64_t t0 = monotonic_nanos();
    uint64_t state = 0x123456789ABCDEF1ULL;
    uint64_t acc = 0;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t op = (uint32_t) ((state >> 28) & 15ULL);
        switch (op) {
            case 0: acc += 3ULL; break;
            case 1: acc ^= 0x55ULL; break;
            case 2: acc += (uint64_t) i; break;
            case 3: acc = acc * 3ULL + 1ULL; break;
            case 4: acc ^= (acc >> 3); break;
            case 5: acc += 17ULL; break;
            case 6: acc -= 5ULL; break;
            case 7: acc ^= 0xAAULL; break;
            case 8: acc += (acc >> 5); break;
            case 9: acc = acc * 5ULL + 7ULL; break;
            case 10: acc ^= (uint64_t) i; break;
            case 11: acc += 31ULL; break;
            case 12: acc -= 13ULL; break;
            case 13: acc ^= (acc >> 7); break;
            case 14: acc += 61ULL; break;
            default: acc ^= 0xFFULL; break;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
