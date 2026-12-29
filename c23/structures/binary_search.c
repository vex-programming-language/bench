/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/BinarySearchBench.vex (1M lookups).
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
    const uint32_t m = 262144u;
    const uint32_t queries = 1000000u;
    uint64_t *arr = (uint64_t *) malloc((size_t) m * sizeof(uint64_t));
    for (uint32_t i = 0u; i < m; i++) {
        arr[i] = (uint64_t) i * 3ULL + (uint64_t) (i & 1u);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t hits = 0;
    uint64_t idx_sum = 0;
    uint64_t state = 0x123456789ABCDEF1ULL;
    for (uint32_t q = 0u; q < queries; q++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint64_t target = (state >> 16) % ((uint64_t) m * 3ULL);
        uint32_t lo = 0u;
        uint32_t hi = m;
        while (lo < hi) {
            uint32_t mid = lo + ((hi - lo) >> 1);
            if (arr[mid] < target) {
                lo = mid + 1u;
            } else {
                hi = mid;
            }
        }
        if (lo < m && arr[lo] == target) {
            hits++;
            idx_sum += (uint64_t) lo;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(arr);
    uint64_t check = idx_sum ^ (hits * 1000003ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
