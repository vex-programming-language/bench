/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/cpu/BoundedSumBench.vex.
 */

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef float v4f32 __attribute__((vector_size(16)));

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

__attribute__((noinline))
static int64_t sum_bounded(const int32_t *arr, uint32_t n)
{
    int64_t total = 0;
    for (uint32_t i = 0; i < n; i++) {
        total += (int64_t) arr[i];
    }
    return total;
}

int main(void)
{
    const uint32_t n = 65536u;
    int32_t *buf = (int32_t *) malloc((size_t) n * sizeof(int32_t));
    if (!buf) {
        return 1;
    }
    for (uint32_t i = 0; i < n; i++) {
        buf[i] = (int32_t) ((i * 7u + 3u) & 1023u);
    }

    uint64_t t0 = monotonic_nanos();
    int64_t acc = 0;
    for (uint32_t rep = 0; rep < 256u; rep++) {
        acc += sum_bounded(buf, n);
    }

    v4f32 v = { 0.0f, 0.0f, 0.0f, 0.0f };
    v4f32 step = { 0.25f, 0.5f, 0.75f, 1.0f };
    for (uint32_t j = 0; j < 2000000u; j++) {
        v = v + step;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t vec_sum = (int64_t) v[0] + (int64_t) v[1] + (int64_t) v[2] + (int64_t) v[3];
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) (acc + vec_sum));
    free(buf);
    return 0;
}
