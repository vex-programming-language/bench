/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/discrete/DiscreteSaxpyBench.vex (1M SAXPY).
 */

#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct SaxpySlice {
    const float *x;
    float *y;
    uint32_t start;
    uint32_t end;
    float alpha;
} SaxpySlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *saxpy_worker(void *arg)
{
    SaxpySlice *s = (SaxpySlice *) arg;
    const float *x = (*s).x;
    float *y = (*s).y;
    float alpha = (*s).alpha;
    for (uint32_t i = (*s).start; i < (*s).end; i++) {
        y[i] = alpha * x[i] + y[i];
    }
    return nullptr;
}

int main(void)
{
    const uint32_t n = 1000000u;
    const uint32_t workers = 4u;
    float *x = (float *) malloc(n * sizeof(float));
    float *y = (float *) malloc(n * sizeof(float));
    for (uint32_t i = 0; i < n; i++) {
        x[i] = (float) (i & 255u) * 0.0625f;
        y[i] = (float) ((i * 3u + 5u) & 255u) * 0.125f;
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    SaxpySlice slices[4];
    uint32_t chunk = n / workers;
    for (uint32_t w = 0; w < workers; w++) {
        slices[w].x = x;
        slices[w].y = y;
        slices[w].start = w * chunk;
        slices[w].end = (w + 1u == workers) ? n : (w + 1u) * chunk;
        slices[w].alpha = 2.5f;
        pthread_create(&threads[w], nullptr, saxpy_worker, &slices[w]);
    }
    for (uint32_t w = 0; w < workers; w++) {
        pthread_join(threads[w], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t checksum = 0;
    for (uint32_t i = 0; i < n; i++) {
        checksum += (int64_t) (y[i] * 32.0f);
    }

    free(x);
    free(y);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) checksum);
    return 0;
}
