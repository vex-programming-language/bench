/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/discrete/DiscreteBlurBench.vex (1M pixels).
 */

#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct BlurSlice {
    const float *src;
    float *dst;
    uint32_t start;
    uint32_t end;
    uint32_t width;
} BlurSlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *blur_worker(void *arg)
{
    BlurSlice *s = (BlurSlice *) arg;
    const float *src = (*s).src;
    float *dst = (*s).dst;
    uint32_t width = (*s).width;
    for (uint32_t gid = (*s).start; gid < (*s).end; gid++) {
        uint32_t x = gid % width;
        uint32_t y = gid / width;
        if (x == 0u || y == 0u || x + 1u >= width || y + 1u >= width) {
            dst[gid] = src[gid];
        } else {
            uint32_t up = gid - width;
            uint32_t dn = gid + width;
            float sum = src[up - 1u] + src[up] + src[up + 1u]
                + src[gid - 1u] + src[gid] + src[gid + 1u]
                + src[dn - 1u] + src[dn] + src[dn + 1u];
            dst[gid] = sum * 0.125f;
        }
    }
    return nullptr;
}

int main(void)
{
    const uint32_t width = 1000u;
    const uint32_t count = width * width;
    const uint32_t workers = 4u;
    float *src = (float *) malloc(count * sizeof(float));
    float *dst = (float *) malloc(count * sizeof(float));
    for (uint32_t i = 0; i < count; i++) {
        src[i] = (float) ((i * 19u + 3u) & 255u) * 0.00390625f;
        dst[i] = 0.0f;
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    BlurSlice slices[4];
    uint32_t chunk = count / workers;
    for (uint32_t w = 0; w < workers; w++) {
        slices[w].src = src;
        slices[w].dst = dst;
        slices[w].start = w * chunk;
        slices[w].end = (w + 1u == workers) ? count : (w + 1u) * chunk;
        slices[w].width = width;
        pthread_create(&threads[w], nullptr, blur_worker, &slices[w]);
    }
    for (uint32_t w = 0; w < workers; w++) {
        pthread_join(threads[w], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t checksum = 0;
    for (uint32_t i = 0; i < count; i++) {
        checksum += (int64_t) (dst[i] * 1000.0f);
    }

    free(src);
    free(dst);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) checksum);
    return 0;
}
