/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/alloc/AllocBench.vex (1,000,000 objects).
 */

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct AllocNode {
    uint64_t a;
    uint64_t b;
    uint64_t c;
} AllocNode;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

__attribute__((noinline))
static AllocNode *make_node(uint64_t a, uint64_t b, uint64_t c)
{
    AllocNode *node = (AllocNode *) malloc(sizeof(AllocNode));
    if (node) {
        (*node).a = a;
        (*node).b = b;
        (*node).c = c;
    }
    return node;
}

__attribute__((noinline))
static uint64_t mix_and_free(AllocNode *node)
{
    uint64_t res = ((*node).a ^ (*node).b) + (*node).c;
    free(node);
    return res;
}

int main(void)
{
    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t i = 0; i < 1000000u; i++) {
        uint64_t v = (uint64_t) i;
        AllocNode *node = make_node(v * 3ULL + 1ULL, v * 7ULL + 5ULL, v * 11ULL + 9ULL);
        acc += mix_and_free(node);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
