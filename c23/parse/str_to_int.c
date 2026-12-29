/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/StrToIntBench.vex (1M ASCII -> u64).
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
    const uint32_t entries = 1000u;
    const uint32_t stride = 10u;
    const uint32_t buf_len = entries * stride;
    uint8_t *buf = (uint8_t *) malloc(buf_len);

    for (uint32_t e = 0; e < entries; e++) {
        uint32_t base = e * stride;
        for (uint32_t d = 0; d < stride; d++) {
            buf[base + d] = (uint8_t) (48u + ((e * 7u + d * 3u + 1u) % 10u));
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t pass = 0; pass < 1000u; pass++) {
        for (uint32_t e = 0; e < entries; e++) {
            uint32_t base = e * stride;
            uint64_t val = 0;
            for (uint32_t d = 0; d < stride; d++) {
                val = val * 10ULL + (uint64_t) (buf[base + d] - 48u);
            }
            acc += (val ^ (uint64_t) pass);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
