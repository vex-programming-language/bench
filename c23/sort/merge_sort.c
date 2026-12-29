/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/sort/MergeSortBench.vex (1M u64 merge sort).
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
    uint64_t *a = (uint64_t *) malloc((size_t) n * sizeof(uint64_t));
    uint64_t *b = (uint64_t *) malloc((size_t) n * sizeof(uint64_t));

    uint64_t state = 0x517CC1B727220A95ULL;
    for (uint32_t i = 0; i < n; i++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        a[i] = state;
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t width = 1u;
    uint32_t parity = 0u;
    while (width < n) {
        uint64_t *src = (parity == 0u) ? a : b;
        uint64_t *dst = (parity == 0u) ? b : a;
        for (uint32_t left = 0u; left < n; left += width * 2u) {
            uint32_t mid = left + width;
            if (mid > n) { mid = n; }
            uint32_t right = left + width * 2u;
            if (right > n) { right = n; }
            uint32_t i = left;
            uint32_t j = mid;
            uint32_t k = left;
            while (i < mid && j < right) {
                if (src[i] <= src[j]) {
                    dst[k++] = src[i++];
                } else {
                    dst[k++] = src[j++];
                }
            }
            while (i < mid) { dst[k++] = src[i++]; }
            while (j < right) { dst[k++] = src[j++]; }
        }
        parity = 1u - parity;
        width *= 2u;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t *out = (parity == 0u) ? a : b;
    uint64_t sorted_ok = 1ULL;
    uint64_t acc = out[0];
    for (uint32_t i = 1u; i < n; i++) {
        if (out[i - 1u] > out[i]) { sorted_ok = 0ULL; }
        if ((i & 1023u) == 0u) { acc ^= out[i] + (uint64_t) i; }
    }
    uint64_t check = (acc ^ out[n - 1u]) + sorted_ok;

    free(a);
    free(b);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
