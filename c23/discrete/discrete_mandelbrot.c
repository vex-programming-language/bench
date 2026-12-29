/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 pthread counterpart to bench/vex/discrete/DiscreteMandelbrotBench.vex (1M pixels).
 */

#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

typedef struct MandelSlice {
    uint32_t *out;
    uint32_t start;
    uint32_t end;
    uint32_t width;
} MandelSlice;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *mandel_worker(void *arg)
{
    MandelSlice *s = (MandelSlice *) arg;
    uint32_t *out = (*s).out;
    uint32_t width = (*s).width;
    for (uint32_t gid = (*s).start; gid < (*s).end; gid++) {
        uint32_t px = gid % width;
        uint32_t py = gid / width;
        int32_t cr = -8192 + (int32_t) px * 12;
        int32_t ci = -6144 + (int32_t) py * 12;
        int32_t zr = 0;
        int32_t zi = 0;
        uint32_t iter = 0;
        while (iter < 64u) {
            int32_t zr2 = (zr * zr) >> 12;
            int32_t zi2 = (zi * zi) >> 12;
            if (zr2 + zi2 > 16384) {
                break;
            }
            int32_t next_r = zr2 - zi2 + cr;
            int32_t next_i = ((zr * zi) >> 11) + ci;
            zr = next_r;
            zi = next_i;
            iter++;
        }
        out[gid] = iter;
    }
    return nullptr;
}

int main(void)
{
    const uint32_t width = 1000u;
    const uint32_t count = width * width;
    const uint32_t workers = 4u;
    uint32_t *out = (uint32_t *) malloc(count * sizeof(uint32_t));

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    MandelSlice slices[4];
    uint32_t chunk = count / workers;
    for (uint32_t w = 0; w < workers; w++) {
        slices[w].out = out;
        slices[w].start = w * chunk;
        slices[w].end = (w + 1u == workers) ? count : (w + 1u) * chunk;
        slices[w].width = width;
        pthread_create(&threads[w], nullptr, mandel_worker, &slices[w]);
    }
    for (uint32_t w = 0; w < workers; w++) {
        pthread_join(threads[w], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t checksum = 0;
    for (uint32_t i = 0; i < count; i++) {
        checksum += (uint64_t) out[i];
    }

    free(out);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) checksum);
    return 0;
}
