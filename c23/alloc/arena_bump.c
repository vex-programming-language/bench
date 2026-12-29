/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/alloc/ArenaBumpBench.vex (1,000,000 bump allocs).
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
    const uint32_t slab_words = 65536u;
    uint64_t *slab = (uint64_t *) calloc(slab_words, sizeof(uint64_t));

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t r = 0; r < 100u; r++) {
        uint32_t cursor = 0;
        for (uint32_t i = 0; i < 10000u; i++) {
            uint32_t words = 2u + (i & 3u);
            if (cursor + words > slab_words) {
                cursor = 0;
            }
            uint64_t tag = ((uint64_t) r * 10000ULL + (uint64_t) i) * 1315423911ULL;
            slab[cursor] = tag;
            slab[cursor + 1u] = tag ^ (uint64_t) words;
            cursor += words;
        }
        uint32_t limit = cursor < slab_words ? cursor : slab_words;
        for (uint32_t k = 0; k < limit; k += 8u) {
            acc += slab[k];
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(slab);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
