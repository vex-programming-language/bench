/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/discrete/DiscreteParticleBench.vex (1M updates).
 */

#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct ParticleSlice {
    float *px;
    float *py;
    float *vx;
    float *vy;
    uint32_t start;
    uint32_t end;
    float dt;
} ParticleSlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *particle_worker(void *arg)
{
    ParticleSlice *s = (ParticleSlice *) arg;
    float *px = (*s).px;
    float *py = (*s).py;
    float *vx = (*s).vx;
    float *vy = (*s).vy;
    float dt = (*s).dt;
    for (uint32_t gid = (*s).start; gid < (*s).end; gid++) {
        float nvx = vx[gid] * 0.995f;
        float nvy = vy[gid] - 9.81f * dt;
        float npx = px[gid] + nvx * dt;
        float npy = py[gid] + nvy * dt;
        if (npy < 0.0f) {
            npy = 0.0f - npy;
            nvy = (0.0f - nvy) * 0.8f;
        }
        px[gid] = npx;
        py[gid] = npy;
        vx[gid] = nvx;
        vy[gid] = nvy;
    }
    return nullptr;
}

int main(void)
{
    const uint32_t n = 250000u;
    const uint32_t workers = 4u;
    float *px = (float *) malloc(n * sizeof(float));
    float *py = (float *) malloc(n * sizeof(float));
    float *vx = (float *) malloc(n * sizeof(float));
    float *vy = (float *) malloc(n * sizeof(float));
    for (uint32_t i = 0; i < n; i++) {
        px[i] = (float) (i & 255u) * 0.1f;
        py[i] = (float) ((i >> 4u) & 255u) * 0.05f + 0.1f;
        vx[i] = (float) ((i * 7u) & 63u) * 0.05f - 1.5f;
        vy[i] = (float) ((i * 11u) & 63u) * 0.05f - 1.0f;
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    ParticleSlice slices[4];
    uint32_t chunk = n / workers;
    for (uint32_t step = 0; step < 4u; step++) {
        for (uint32_t w = 0; w < workers; w++) {
            slices[w].px = px;
            slices[w].py = py;
            slices[w].vx = vx;
            slices[w].vy = vy;
            slices[w].start = w * chunk;
            slices[w].end = (w + 1u == workers) ? n : (w + 1u) * chunk;
            slices[w].dt = 0.016f;
            pthread_create(&threads[w], nullptr, particle_worker, &slices[w]);
        }
        for (uint32_t w = 0; w < workers; w++) {
            pthread_join(threads[w], nullptr);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    double sum = 0.0;
    for (uint32_t i = 0; i < n; i++) {
        sum += (double) px[i] + (double) py[i];
    }

    free(px);
    free(py);
    free(vx);
    free(vy);

    int64_t checksum = (int64_t) (sum * 10.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) checksum);
    return 0;
}
