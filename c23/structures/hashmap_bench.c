/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/HashMapBench.vex (1,000,000 ops).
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

__attribute__((noinline))
static uint64_t run_table(uint64_t *keys, uint64_t *vals, uint32_t mask)
{
    for (uint32_t i = 0; i < 500000u; i++) {
        uint64_t k = (uint64_t) i * 2654435761ULL + 1ULL;
        uint64_t v = (uint64_t) i * 17ULL + 3ULL;
        uint32_t idx = (uint32_t) ((k ^ (k >> 16)) & (uint64_t) mask);
        while (keys[idx] != 0ULL && keys[idx] != k) {
            idx = (idx + 1u) & mask;
        }
        keys[idx] = k;
        vals[idx] = v;
    }
    uint64_t found_sum = 0;
    for (uint32_t i = 0; i < 500000u; i++) {
        uint64_t k = (uint64_t) i * 2654435761ULL + 1ULL;
        uint32_t idx = (uint32_t) ((k ^ (k >> 16)) & (uint64_t) mask);
        while (keys[idx] != 0ULL) {
            if (keys[idx] == k) {
                found_sum += vals[idx];
                break;
            }
            idx = (idx + 1u) & mask;
        }
    }
    return found_sum;
}

int main(void)
{
    const uint32_t cap = 1048576u;
    const uint32_t mask = cap - 1u;
    uint64_t *keys = (uint64_t *) calloc(cap, sizeof(uint64_t));
    uint64_t *vals = (uint64_t *) calloc(cap, sizeof(uint64_t));
    if (!keys || !vals) {
        return 1;
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t check = run_table(keys, vals, mask);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    free(keys);
    free(vals);
    return 0;
}
