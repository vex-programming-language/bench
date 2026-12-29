/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/geo/PointInPolyBench.vex (1M 2D queries).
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
    const uint32_t verts = 16u;
    const uint32_t queries = 1000000u;
    const int64_t vx[16] = {1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190, 0, 190, 707, 460};
    const int64_t vy[16] = {0, 190, 707, 460, 1000, 460, 707, 190, 0, -190, -707, -460, -1000, -460, -707, -190};

    uint64_t t0 = monotonic_nanos();
    uint64_t inside_count = 0;
    uint64_t weighted = 0;
    for (uint32_t q = 0u; q < queries; q++) {
        int64_t px = (int64_t) ((q * 37u) % 2000u) - 1000;
        int64_t py = (int64_t) ((q * 97u + 13u) % 2000u) - 1000;
        uint32_t inside = 0u;
        uint32_t j = verts - 1u;
        for (uint32_t i = 0u; i < verts; i++) {
            int64_t x1 = vx[i], y1 = vy[i], x2 = vx[j], y2 = vy[j];
            if ((y1 > py) != (y2 > py)) {
                int64_t lhs = (px - x1) * (y2 - y1);
                int64_t rhs = (x2 - x1) * (py - y1);
                if (y2 > y1) {
                    if (lhs < rhs) { inside ^= 1u; }
                } else {
                    if (lhs > rhs) { inside ^= 1u; }
                }
            }
            j = i;
        }
        if (inside == 1u) {
            inside_count++;
            weighted += (uint64_t) (q & 1023u);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t check = weighted ^ (inside_count * 1000003ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
