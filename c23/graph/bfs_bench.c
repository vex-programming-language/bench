/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/graph/BfsBench.vex (200k V, 1M E BFS).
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
    const uint32_t v_count = 200000u;
    const uint32_t deg = 5u;
    const uint32_t e_count = v_count * deg;
    const uint32_t inf = 0xFFFFFFFFu;
    uint32_t *adj = (uint32_t *) malloc((size_t) e_count * sizeof(uint32_t));
    uint32_t *dist = (uint32_t *) malloc((size_t) v_count * sizeof(uint32_t));
    uint32_t *queue = (uint32_t *) malloc((size_t) v_count * sizeof(uint32_t));

    for (uint32_t u = 0u; u < v_count; u++) {
        dist[u] = inf;
        uint32_t base = u * deg;
        for (uint32_t e = 0u; e < deg; e++) {
            uint64_t dst = ((uint64_t) u * 131ULL + (uint64_t) e * 997ULL + 17ULL) % (uint64_t) v_count;
            adj[base + e] = (uint32_t) dst;
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t head = 0u;
    uint32_t tail = 1u;
    dist[0] = 0u;
    queue[0] = 0u;

    while (head < tail) {
        uint32_t u = queue[head++];
        uint32_t next_d = dist[u] + 1u;
        uint32_t base = u * deg;
        for (uint32_t e = 0u; e < deg; e++) {
            uint32_t w = adj[base + e];
            if (dist[w] == inf) {
                dist[w] = next_d;
                queue[tail++] = w;
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t reached = 0;
    uint64_t acc = 0;
    for (uint32_t v = 0u; v < v_count; v++) {
        if (dist[v] != inf) {
            reached++;
            acc += (uint64_t) dist[v] * (uint64_t) (v + 1u);
        }
    }
    uint64_t check = acc ^ (reached * 1000003ULL);

    free(adj);
    free(dist);
    free(queue);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
