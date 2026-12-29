/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/graph/DijkstraBench.vex (100k V, 1M E).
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
    const uint32_t v_count = 100000u;
    const uint32_t deg = 10u;
    const uint32_t e_count = v_count * deg;
    const uint32_t heap_cap = 1200000u;
    const uint64_t inf = 0x3FFFFFFFFFFFFFFFULL;

    uint32_t *adj_dst = (uint32_t *) malloc((size_t) e_count * sizeof(uint32_t));
    uint32_t *adj_w = (uint32_t *) malloc((size_t) e_count * sizeof(uint32_t));
    uint64_t *dist = (uint64_t *) malloc((size_t) v_count * sizeof(uint64_t));
    uint64_t *heap_dist = (uint64_t *) malloc((size_t) heap_cap * sizeof(uint64_t));
    uint32_t *heap_node = (uint32_t *) malloc((size_t) heap_cap * sizeof(uint32_t));

    for (uint32_t u = 0u; u < v_count; u++) {
        dist[u] = inf;
        uint32_t base = u * deg;
        for (uint32_t e = 0u; e < deg; e++) {
            uint64_t dst = ((uint64_t) u * 73ULL + (uint64_t) e * 1009ULL + 31ULL) % (uint64_t) v_count;
            uint32_t w = ((u + e * 17u) & 63u) + 1u;
            adj_dst[base + e] = (uint32_t) dst;
            adj_w[base + e] = w;
        }
    }

    uint64_t t0 = monotonic_nanos();
    dist[0] = 0ULL;
    heap_dist[0] = 0ULL;
    heap_node[0] = 0u;
    uint32_t h_size = 1u;

    while (h_size > 0u) {
        uint64_t d = heap_dist[0];
        uint32_t u = heap_node[0];
        h_size--;
        if (h_size > 0u) {
            heap_dist[0] = heap_dist[h_size];
            heap_node[0] = heap_node[h_size];
            uint32_t cur = 0u;
            for (;;) {
                uint32_t left = (cur << 1) + 1u;
                if (left >= h_size) { break; }
                uint32_t smallest = left;
                uint32_t right = left + 1u;
                if (right < h_size && heap_dist[right] < heap_dist[left]) {
                    smallest = right;
                }
                if (heap_dist[cur] <= heap_dist[smallest]) { break; }
                uint64_t td = heap_dist[cur]; heap_dist[cur] = heap_dist[smallest]; heap_dist[smallest] = td;
                uint32_t tn = heap_node[cur]; heap_node[cur] = heap_node[smallest]; heap_node[smallest] = tn;
                cur = smallest;
            }
        }
        if (d > dist[u]) { continue; }
        uint32_t base = u * deg;
        for (uint32_t e = 0u; e < deg; e++) {
            uint32_t v = adj_dst[base + e];
            uint64_t nd = d + (uint64_t) adj_w[base + e];
            if (nd < dist[v]) {
                dist[v] = nd;
                if (h_size < heap_cap) {
                    uint32_t cur = h_size++;
                    heap_dist[cur] = nd;
                    heap_node[cur] = v;
                    while (cur > 0u) {
                        uint32_t parent = (cur - 1u) >> 1;
                        if (heap_dist[parent] <= heap_dist[cur]) { break; }
                        uint64_t td = heap_dist[parent]; heap_dist[parent] = heap_dist[cur]; heap_dist[cur] = td;
                        uint32_t tn = heap_node[parent]; heap_node[parent] = heap_node[cur]; heap_node[cur] = tn;
                        cur = parent;
                    }
                }
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t reached = 0;
    uint64_t acc = 0;
    for (uint32_t v = 0u; v < v_count; v++) {
        if (dist[v] != inf) {
            reached++;
            acc += dist[v] ^ ((uint64_t) v * 131ULL);
        }
    }
    uint64_t check = acc ^ (reached * 1000003ULL);

    free(adj_dst);
    free(adj_w);
    free(dist);
    free(heap_dist);
    free(heap_node);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
