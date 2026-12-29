/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/RaySphereBench.vex (1,000,000 ray tests).
 */

#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    uint64_t t0 = monotonic_nanos();
    double cx = 0.0;
    double cy = 0.0;
    double cz = -5.0;
    double r2 = 2.25;
    double dist_acc = 0.0;
    uint64_t hits = 0;

    for (uint32_t i = 0; i < 1000000u; i++) {
        double dx = ((double) (i & 1023u) - 511.5) * 0.002;
        double dy = ((double) ((i >> 10u) & 1023u) - 511.5) * 0.002;
        double dz = -1.0;
        double ox = 0.0 - cx;
        double oy = 0.0 - cy;
        double oz = 0.0 - cz;
        double a = dx * dx + dy * dy + dz * dz;
        double b = ox * dx + oy * dy + oz * dz;
        double c = ox * ox + oy * oy + oz * oz - r2;
        double disc = b * b - a * c;
        if (disc >= 0.0) {
            double t = (-b - sqrt(disc)) / a;
            if (t > 0.0) {
                dist_acc += t;
                hits += 1ULL;
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    int64_t check = (int64_t) (dist_acc * 100.0) + (int64_t) hits;
    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
