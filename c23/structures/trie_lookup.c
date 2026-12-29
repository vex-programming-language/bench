/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/TrieLookupBench.vex (1M lookups).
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
    const uint32_t max_nodes = 40000u;
    const uint32_t alpha = 16u;
    const uint32_t child_len = max_nodes * alpha;
    const uint32_t key_count = 4096u;
    const uint32_t queries = 1000000u;

    uint32_t *child = (uint32_t *) calloc((size_t) child_len, sizeof(uint32_t));
    uint32_t *val = (uint32_t *) calloc((size_t) max_nodes, sizeof(uint32_t));

    uint32_t node_count = 1u;
    for (uint32_t k = 0u; k < key_count; k++) {
        uint32_t cur = 0u;
        uint64_t code = ((uint64_t) k * 2654435761ULL) ^ 0xA5A5A5A5ULL;
        for (uint32_t d = 0u; d < 8u; d++) {
            uint32_t sym = (uint32_t) ((code >> (d * 4u)) & 15ULL);
            uint32_t edge = cur * alpha + sym;
            uint32_t nxt = child[edge];
            if (nxt == 0u) {
                nxt = node_count++;
                child[edge] = nxt;
            }
            cur = nxt;
        }
        val[cur] = k + 1u;
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t hits = 0;
    uint64_t val_sum = 0;
    uint64_t state = 0x3C6EF372FE94F82BULL;
    for (uint32_t q = 0u; q < queries; q++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t k = (uint32_t) ((state >> 20) & 4095ULL);
        uint64_t code = ((uint64_t) k * 2654435761ULL) ^ 0xA5A5A5A5ULL;
        if ((q & 1u) == 1u) {
            code ^= 0x0F00ULL;
        }
        uint32_t cur = 0u;
        uint32_t found = 1u;
        for (uint32_t d = 0u; d < 8u; d++) {
            uint32_t sym = (uint32_t) ((code >> (d * 4u)) & 15ULL);
            uint32_t nxt = child[cur * alpha + sym];
            if (nxt == 0u) {
                found = 0u;
                break;
            }
            cur = nxt;
        }
        if (found == 1u && val[cur] != 0u) {
            hits++;
            val_sum += (uint64_t) val[cur];
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(child);
    free(val);
    uint64_t check = val_sum ^ (hits * 1000003ULL) ^ (uint64_t) node_count;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
