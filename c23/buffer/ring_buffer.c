/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/buffer/RingBufferBench.vex (1,000,000 push+pop).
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
    const uint32_t cap = 4096u;
    const uint32_t mask = cap - 1u;
    uint64_t *ring = (uint64_t *) malloc(cap * sizeof(uint64_t));

    uint64_t t0 = monotonic_nanos();
    uint32_t head = 0;
    uint32_t tail = 0;
    uint64_t acc = 0;
    uint64_t seq = 1;
    for (uint32_t burst = 0; burst < 15625u; burst++) {
        for (uint32_t k = 0; k < 64u; k++) {
            ring[head & mask] = seq * 6364136223846793005ULL + 1ULL;
            head++;
            seq++;
        }
        for (uint32_t k = 0; k < 64u; k++) {
            acc += (ring[tail & mask] ^ (uint64_t) burst);
            tail++;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(ring);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
