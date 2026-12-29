/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/geo/BvhIntersectBench.vex (1M rays BVH).
 */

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
    const uint32_t nodes = 63u;
    const uint32_t rays = 1000000u;
    double min_x[63], max_x[63], min_y[63], max_y[63], min_z[63], max_z[63];
    uint32_t stack[32];

    for (uint32_t leaf = 0u; leaf < 32u; leaf++) {
        uint32_t idx = 31u + leaf;
        double lx = (double) (leaf & 7u) * 2.0 - 8.0;
        double ly = (double) (leaf >> 3) * 2.0 - 4.0;
        min_x[idx] = lx; max_x[idx] = lx + 1.5;
        min_y[idx] = ly; max_y[idx] = ly + 1.5;
        min_z[idx] = 2.0; max_z[idx] = 4.0;
    }
    for (int32_t p = 30; p >= 0; p--) {
        uint32_t l = (uint32_t) p * 2u + 1u, r = l + 1u;
        min_x[p] = min_x[l] < min_x[r] ? min_x[l] : min_x[r];
        max_x[p] = max_x[l] > max_x[r] ? max_x[l] : max_x[r];
        min_y[p] = min_y[l] < min_y[r] ? min_y[l] : min_y[r];
        max_y[p] = max_y[l] > max_y[r] ? max_y[l] : max_y[r];
        min_z[p] = min_z[l] < min_z[r] ? min_z[l] : min_z[r];
        max_z[p] = max_z[l] > max_z[r] ? max_z[l] : max_z[r];
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t hits = 0;
    uint64_t leaf_sum = 0;
    for (uint32_t r = 0u; r < rays; r++) {
        double ox = (double) ((int32_t) (r & 63u) - 32) * 0.25;
        double oy = (double) ((int32_t) ((r >> 6) & 31u) - 16) * 0.25;
        double inv_dx = ((r & 1u) == 0u) ? 4.0 : -4.0;
        double inv_dy = ((r & 2u) == 0u) ? 4.0 : -4.0;

        uint32_t sp = 1u;
        stack[0] = 0u;
        while (sp > 0u) {
            uint32_t idx = stack[--sp];
            double tx1 = (min_x[idx] - ox) * inv_dx;
            double tx2 = (max_x[idx] - ox) * inv_dx;
            double tmin = tx1 < tx2 ? tx1 : tx2;
            double tmax = tx1 > tx2 ? tx1 : tx2;

            double ty1 = (min_y[idx] - oy) * inv_dy;
            double ty2 = (max_y[idx] - oy) * inv_dy;
            double tymin = ty1 < ty2 ? ty1 : ty2;
            double tymax = ty1 > ty2 ? ty1 : ty2;
            if (tymin > tmin) { tmin = tymin; }
            if (tymax < tmax) { tmax = tymax; }

            double tz1 = min_z[idx];
            double tz2 = max_z[idx];
            if (tz1 > tmin) { tmin = tz1; }
            if (tz2 < tmax) { tmax = tz2; }

            if (tmax >= tmin && tmax >= 0.0) {
                if (idx >= 31u) {
                    hits++;
                    leaf_sum += (uint64_t) (idx - 31u);
                } else {
                    stack[sp++] = idx * 2u + 1u;
                    stack[sp++] = idx * 2u + 2u;
                }
            }
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    (void) nodes;
    uint64_t check = leaf_sum ^ (hits * 1000003ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
