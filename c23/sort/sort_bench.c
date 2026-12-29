/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/sort/SortBench.vex (1,000,000 u32 radix sort).
 */

#include <stdbool.h>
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

__attribute__((noinline))
static void radix_pass(const uint32_t *src, uint32_t *dst, uint32_t *counts, uint32_t n, uint32_t shift)
{
    for (uint32_t b = 0; b < 256u; b++) {
        counts[b] = 0u;
    }
    for (uint32_t i = 0; i < n; i++) {
        uint32_t bucket = (src[i] >> shift) & 255u;
        counts[bucket] += 1u;
    }
    uint32_t sum = 0u;
    for (uint32_t b = 0; b < 256u; b++) {
        uint32_t c = counts[b];
        counts[b] = sum;
        sum += c;
    }
    for (uint32_t i = 0; i < n; i++) {
        uint32_t v = src[i];
        uint32_t bucket = (v >> shift) & 255u;
        uint32_t pos = counts[bucket];
        dst[pos] = v;
        counts[bucket] = pos + 1u;
    }
}

int main(void)
{
    const uint32_t n = 1000000u;
    uint32_t *a = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    uint32_t *b = (uint32_t *) malloc((size_t) n * sizeof(uint32_t));
    uint32_t counts[256];
    if (!a || !b) {
        return 1;
    }

    uint32_t x = 2463534242u;
    for (uint32_t i = 0; i < n; i++) {
        x ^= x << 13;
        x ^= x >> 17;
        x ^= x << 5;
        a[i] = x;
    }

    uint64_t t0 = monotonic_nanos();
    radix_pass(a, b, counts, n, 0u);
    radix_pass(b, a, counts, n, 8u);
    radix_pass(a, b, counts, n, 16u);
    radix_pass(b, a, counts, n, 24u);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    bool sorted = true;
    for (uint32_t i = 1u; i < n; i++) {
        if (a[i] < a[i - 1u]) {
            sorted = false;
            break;
        }
    }
    uint64_t check = (uint64_t) a[0] + (uint64_t) a[500000] + (uint64_t) a[999999];
    free(a);
    free(b);

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return sorted ? 0 : 1;
}
