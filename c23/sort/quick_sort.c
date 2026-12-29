/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/sort/QuickSortBench.vex (1M u64 quicksort).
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
    const uint32_t n = 1000000u;
    const uint32_t stack_cap = 256u;
    uint64_t *arr = (uint64_t *) malloc((size_t) n * sizeof(uint64_t));
    uint32_t st_lo[256];
    uint32_t st_hi[256];

    uint64_t state = 0x9E3779B97F4A7C15ULL;
    for (uint32_t i = 0; i < n; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        arr[i] = state;
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t top = 1u;
    st_lo[0] = 0u;
    st_hi[0] = n - 1u;

    while (top > 0u) {
        top--;
        uint32_t lo = st_lo[top];
        uint32_t hi = st_hi[top];
        if (lo >= hi || hi >= n) {
            continue;
        }
        uint32_t mid = lo + ((hi - lo) >> 1);
        uint64_t pivot = arr[mid];
        uint32_t i = lo;
        uint32_t j = hi;
        while (i <= j) {
            while (i < n && arr[i] < pivot) {
                i++;
            }
            while (j < n && arr[j] > pivot) {
                if (j == 0u) {
                    break;
                }
                j--;
            }
            if (i <= j) {
                uint64_t tmp = arr[i];
                arr[i] = arr[j];
                arr[j] = tmp;
                i++;
                if (j == 0u) {
                    break;
                }
                j--;
            }
        }
        if (lo < j && hi > i) {
            uint32_t left_len = j - lo;
            uint32_t right_len = hi - i;
            if (left_len > right_len) {
                if (top < stack_cap) { st_lo[top] = lo; st_hi[top] = j; top++; }
                if (top < stack_cap) { st_lo[top] = i; st_hi[top] = hi; top++; }
            } else {
                if (top < stack_cap) { st_lo[top] = i; st_hi[top] = hi; top++; }
                if (top < stack_cap) { st_lo[top] = lo; st_hi[top] = j; top++; }
            }
        } else if (lo < j) {
            if (top < stack_cap) { st_lo[top] = lo; st_hi[top] = j; top++; }
        } else if (i < hi) {
            if (top < stack_cap) { st_lo[top] = i; st_hi[top] = hi; top++; }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t sorted_ok = 1ULL;
    uint64_t acc = arr[0];
    for (uint32_t i = 1u; i < n; i++) {
        if (arr[i - 1u] > arr[i]) {
            sorted_ok = 0ULL;
        }
        if ((i & 1023u) == 0u) {
            acc ^= arr[i] + (uint64_t) i;
        }
    }
    uint64_t check = (acc ^ arr[n - 1u]) + sorted_ok;

    free(arr);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
