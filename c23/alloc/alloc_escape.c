/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/alloc/AllocEscapeBench.vex (1,000,000 escaping objects).
 */

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct EscapeNode {
    uint64_t a;
    uint64_t b;
    uint64_t c;
} EscapeNode;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    const uint32_t batch = 10000u;
    const uint32_t rounds = 100u;
    EscapeNode **slots = (EscapeNode **) malloc(batch * sizeof(EscapeNode *));

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t r = 0; r < rounds; r++) {
        uint64_t base = (uint64_t) r * (uint64_t) batch;
        for (uint32_t i = 0; i < batch; i++) {
            uint64_t v = base + (uint64_t) i;
            EscapeNode *node = (EscapeNode *) malloc(sizeof(EscapeNode));
            (*node).a = v * 3ULL + 1ULL;
            (*node).b = v * 7ULL + 5ULL;
            (*node).c = v * 11ULL + 9ULL;
            slots[i] = node;
        }
        for (uint32_t i = 0; i < batch; i++) {
            EscapeNode *node = slots[i];
            acc += ((*node).a ^ (*node).b) + (*node).c;
            free(node);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(slots);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
