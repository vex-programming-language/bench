/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/MinHeapBench.vex (1M heap ops).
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
    const uint32_t cap = 500000u;
    uint64_t *heap = (uint64_t *) malloc((size_t) cap * sizeof(uint64_t));

    uint64_t t0 = monotonic_nanos();
    uint32_t size = 0u;
    uint64_t state = 0x243F6A8885A308D3ULL;
    for (uint32_t i = 0u; i < cap; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t cur = size++;
        heap[cur] = state;
        while (cur > 0u) {
            uint32_t parent = (cur - 1u) >> 1;
            if (heap[parent] <= heap[cur]) {
                break;
            }
            uint64_t tmp = heap[parent];
            heap[parent] = heap[cur];
            heap[cur] = tmp;
            cur = parent;
        }
    }

    uint64_t acc = 0;
    uint64_t prev = 0;
    uint64_t ok = 1;
    for (uint32_t i = 0u; i < cap; i++) {
        uint64_t top = heap[0];
        if (i > 0u && top < prev) {
            ok = 0;
        }
        prev = top;
        acc ^= top + (uint64_t) i * 131ULL;
        size--;
        if (size > 0u) {
            heap[0] = heap[size];
            uint32_t cur = 0u;
            for (;;) {
                uint32_t left = (cur << 1) + 1u;
                if (left >= size) {
                    break;
                }
                uint32_t smallest = left;
                uint32_t right = left + 1u;
                if (right < size && heap[right] < heap[left]) {
                    smallest = right;
                }
                if (heap[cur] <= heap[smallest]) {
                    break;
                }
                uint64_t tmp = heap[cur];
                heap[cur] = heap[smallest];
                heap[smallest] = tmp;
                cur = smallest;
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(heap);
    uint64_t check = acc + ok;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
