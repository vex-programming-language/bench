/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/IntToStrBench.vex (1M u64 -> ASCII).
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
    uint8_t tmp[24];

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    uint64_t state = 12345678901ULL;
    for (uint32_t i = 0; i < 1000000u; i++) {
        state = (state * 1103515245ULL + 12345ULL) & 0x7FFFFFFFULL;
        uint64_t v = state + (uint64_t) i * 7ULL;
        uint32_t len = 0;
        if (v == 0ULL) {
            tmp[0] = 48u;
            len = 1u;
        } else {
            while (v > 0ULL && len < 24u) {
                uint64_t q = v / 10ULL;
                uint64_t r = v - q * 10ULL;
                tmp[len] = (uint8_t) (48ULL + r);
                len++;
                v = q;
            }
        }
        for (uint32_t k = 0; k < len; k++) {
            acc += (uint64_t) tmp[k] * (uint64_t) (k + 1u);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
