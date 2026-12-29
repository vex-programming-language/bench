/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/discrete/DiscreteNBodyBench.vex (1M pairs).
 */

#include <math.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct NBodySlice {
    const float *px;
    const float *py;
    const float *pz;
    float *ax;
    float *ay;
    float *az;
    uint32_t start;
    uint32_t end;
    uint32_t n;
} NBodySlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *nbody_worker(void *arg)
{
    NBodySlice *s = (NBodySlice *) arg;
    const float *px = (*s).px;
    const float *py = (*s).py;
    const float *pz = (*s).pz;
    float *ax = (*s).ax;
    float *ay = (*s).ay;
    float *az = (*s).az;
    uint32_t n = (*s).n;
    for (uint32_t gid = (*s).start; gid < (*s).end; gid++) {
        float xi = px[gid];
        float yi = py[gid];
        float zi = pz[gid];
        float fx = 0.0f;
        float fy = 0.0f;
        float fz = 0.0f;
        for (uint32_t j = 0; j < n; j++) {
            float dx = px[j] - xi;
            float dy = py[j] - yi;
            float dz = pz[j] - zi;
            float dist2 = dx * dx + dy * dy + dz * dz + 0.01f;
            float inv = 1.0f / sqrtf(dist2);
            float inv3 = inv * inv * inv;
            fx += dx * inv3;
            fy += dy * inv3;
            fz += dz * inv3;
        }
        ax[gid] = fx;
        ay[gid] = fy;
        az[gid] = fz;
    }
    return nullptr;
}

int main(void)
{
    const uint32_t n = 1000u;
    const uint32_t workers = 4u;
    float *px = (float *) malloc(n * sizeof(float));
    float *py = (float *) malloc(n * sizeof(float));
    float *pz = (float *) malloc(n * sizeof(float));
    float *ax = (float *) malloc(n * sizeof(float));
    float *ay = (float *) malloc(n * sizeof(float));
    float *az = (float *) malloc(n * sizeof(float));

    for (uint32_t i = 0; i < n; i++) {
        px[i] = (float) ((i * 13u) & 255u) * 0.05f - 6.4f;
        py[i] = (float) ((i * 29u + 7u) & 255u) * 0.05f - 6.4f;
        pz[i] = (float) ((i * 43u + 11u) & 255u) * 0.05f - 6.4f;
        ax[i] = 0.0f;
        ay[i] = 0.0f;
        az[i] = 0.0f;
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    NBodySlice slices[4];
    uint32_t chunk = n / workers;
    for (uint32_t w = 0; w < workers; w++) {
        slices[w].px = px;
        slices[w].py = py;
        slices[w].pz = pz;
        slices[w].ax = ax;
        slices[w].ay = ay;
        slices[w].az = az;
        slices[w].start = w * chunk;
        slices[w].end = (w + 1u == workers) ? n : (w + 1u) * chunk;
        slices[w].n = n;
        pthread_create(&threads[w], nullptr, nbody_worker, &slices[w]);
    }
    for (uint32_t w = 0; w < workers; w++) {
        pthread_join(threads[w], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    double sum = 0.0;
    for (uint32_t i = 0; i < n; i++) {
        sum += (double) ax[i] + (double) ay[i] + (double) az[i];
    }

    free(px);
    free(py);
    free(pz);
    free(ax);
    free(ay);
    free(az);

    int64_t checksum = (int64_t) (sum * 100.0);
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) checksum);
    return 0;
}
