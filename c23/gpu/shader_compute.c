/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/gpu/ShaderComputeBench.vex (16 x 262k lanes).
 */

#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct ShadeSlice {
    const float *a;
    const float *b;
    float *out;
    uint32_t start;
    uint32_t end;
    float gain;
} ShadeSlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *shade_worker(void *arg)
{
    ShadeSlice *s = (ShadeSlice *) arg;
    const float *a = (*s).a;
    const float *b = (*s).b;
    float *out = (*s).out;
    float gain = (*s).gain;
    for (uint32_t i = (*s).start; i < (*s).end; i++) {
        float v = a[i] * gain + b[i];
        out[i] = v * 0.5f + 1.0f;
    }
    return nullptr;
}

int main(void)
{
    const uint32_t count = 262144u;
    const uint32_t workers = 4u;
    float *a = (float *) malloc(count * sizeof(float));
    float *b = (float *) malloc(count * sizeof(float));
    float *out = (float *) malloc(count * sizeof(float));

    for (uint32_t i = 0; i < count; i++) {
        a[i] = (float) (i & 255u) * 0.0625f;
        b[i] = (float) ((i + 17u) & 255u) * 0.125f;
        out[i] = 0.0f;
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    ShadeSlice slices[4];
    uint32_t chunk = count / workers;
    for (uint32_t frame = 0; frame < 16u; frame++) {
        for (uint32_t w = 0; w < workers; w++) {
            slices[w].a = a;
            slices[w].b = b;
            slices[w].out = out;
            slices[w].start = w * chunk;
            slices[w].end = (w + 1u == workers) ? count : (w + 1u) * chunk;
            slices[w].gain = 1.5f;
            pthread_create(&threads[w], nullptr, shade_worker, &slices[w]);
        }
        for (uint32_t w = 0; w < workers; w++) {
            pthread_join(threads[w], nullptr);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t checksum = 0;
    for (uint32_t i = 0; i < count; i++) {
        checksum += (int64_t) (out[i] * 64.0f);
    }

    free(a);
    free(b);
    free(out);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) checksum);
    return 0;
}
