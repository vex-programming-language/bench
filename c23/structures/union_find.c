/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/UnionFindBench.vex (1M DSU ops).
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
    const uint32_t n = 250000u;
    const uint32_t ops = 500000u;
    uint32_t *parent = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    uint8_t *rank = (uint8_t *) malloc((size_t) n * sizeof(uint8_t));

    for (uint32_t i = 0u; i < n; i++) {
        parent[i] = i;
        rank[i] = 0u;
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t state = 0xD1B54A32D192ED03ULL;
    uint64_t merges = 0;
    for (uint32_t i = 0u; i < ops; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t x = (uint32_t) ((state >> 16) % (uint64_t) n);
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t y = (uint32_t) ((state >> 16) % (uint64_t) n);

        while (parent[x] != x) {
            uint32_t gp = parent[parent[x]];
            parent[x] = gp;
            x = gp;
        }
        while (parent[y] != y) {
            uint32_t gp = parent[parent[y]];
            parent[y] = gp;
            y = gp;
        }
        if (x != y) {
            uint8_t rx = rank[x];
            uint8_t ry = rank[y];
            if (rx < ry) {
                parent[x] = y;
            } else if (rx > ry) {
                parent[y] = x;
            } else {
                parent[y] = x;
                rank[x] = (uint8_t) (rx + 1u);
            }
            merges++;
        }
    }

    uint64_t root_sum = 0;
    for (uint32_t i = 0u; i < ops; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t x = (uint32_t) ((state >> 16) % (uint64_t) n);
        while (parent[x] != x) {
            uint32_t gp = parent[parent[x]];
            parent[x] = gp;
            x = gp;
        }
        root_sum += (uint64_t) x;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(parent);
    free(rank);
    uint64_t check = root_sum ^ (merges * 1000003ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
