/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/buffer/SoaVsAosBench.vex (1M SoA + AoS records).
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
    const uint32_t n = 500000u;
    float *sx = (float *) malloc(n * sizeof(float));
    float *sy = (float *) malloc(n * sizeof(float));
    float *sz = (float *) malloc(n * sizeof(float));
    float *sw = (float *) malloc(n * sizeof(float));
    float *aos = (float *) malloc(n * 4u * sizeof(float));

    for (uint32_t i = 0; i < n; i++) {
        float x = (float) (i & 63u) * 0.0625f;
        float y = (float) ((i + 7u) & 63u) * 0.125f;
        float z = (float) ((i + 19u) & 63u) * 0.25f;
        float w = (float) ((i + 31u) & 63u) * 0.5f;
        sx[i] = x;
        sy[i] = y;
        sz[i] = z;
        sw[i] = w;
        uint32_t b = i * 4u;
        aos[b] = x;
        aos[b + 1u] = y;
        aos[b + 2u] = z;
        aos[b + 3u] = w;
    }

    uint64_t t0 = monotonic_nanos();
    double soa_sum = 0.0;
    for (uint32_t i = 0; i < n; i++) {
        float d = sx[i] * 0.5f + sy[i] * 0.25f + sz[i] * 0.125f + sw[i] * 0.0625f;
        soa_sum += (double) d;
    }
    double aos_sum = 0.0;
    for (uint32_t i = 0; i < n; i++) {
        uint32_t b = i * 4u;
        float d = aos[b] * 0.5f + aos[b + 1u] * 0.25f + aos[b + 2u] * 0.125f + aos[b + 3u] * 0.0625f;
        aos_sum += (double) d;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(sx);
    free(sy);
    free(sz);
    free(sw);
    free(aos);

    int64_t check = (int64_t) ((soa_sum + aos_sum) * 16.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
