/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/math/MatrixBench.vex (1,000,000 mat4*vec4).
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

__attribute__((noinline))
static int64_t run_matrix(uint32_t count)
{
    const double m00 = 0.866, m01 = -0.5,  m02 = 0.1,  m03 = 1.25;
    const double m10 = 0.5,   m11 = 0.866, m12 = -0.2, m13 = -0.75;
    const double m20 = -0.1,  m21 = 0.2,   m22 = 0.95, m23 = 0.5;
    const double m30 = 0.0,   m31 = 0.0,   m32 = 0.0,  m33 = 1.0;

    double sum_x = 0.0;
    double sum_y = 0.0;
    double sum_z = 0.0;
    for (uint32_t i = 0; i < count; i++) {
        double vx = (double) (i & 255u) * 0.01;
        double vy = (double) ((i * 3u) & 255u) * 0.01;
        double vz = (double) ((i * 7u) & 255u) * 0.01;
        double vw = 1.0;
        double rx = m00 * vx + m01 * vy + m02 * vz + m03 * vw;
        double ry = m10 * vx + m11 * vy + m12 * vz + m13 * vw;
        double rz = m20 * vx + m21 * vy + m22 * vz + m23 * vw;
        double rw = m30 * vx + m31 * vy + m32 * vz + m33 * vw;
        sum_x += rx;
        sum_y += ry;
        sum_z += rz + rw;
    }
    return (int64_t) (sum_x * 10.0) + (int64_t) (sum_y * 10.0) + (int64_t) (sum_z * 10.0);
}

int main(void)
{
    volatile uint32_t count = 1000000u;
    uint64_t t0 = monotonic_nanos();
    int64_t check = run_matrix(count);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%lld\n", (unsigned long long) elapsed_ns, (long long) check);
    return 0;
}
