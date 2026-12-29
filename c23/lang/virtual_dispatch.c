/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/lang/VirtualDispatchBench.vex (1M vcalls).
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

typedef struct DispatchOp DispatchOp;
typedef struct {
    uint64_t (*apply)(const DispatchOp *self, uint64_t acc, uint64_t x);
} DispatchVtable;

struct DispatchOp {
    const DispatchVtable *vtable;
};

__attribute__((noinline))
static uint64_t op_add(const DispatchOp *self, uint64_t acc, uint64_t x)
{
    (void) self;
    return acc + x + 7ULL;
}

__attribute__((noinline))
static uint64_t op_xor(const DispatchOp *self, uint64_t acc, uint64_t x)
{
    (void) self;
    return acc ^ (x * 3ULL + 11ULL);
}

__attribute__((noinline))
static uint64_t op_mul(const DispatchOp *self, uint64_t acc, uint64_t x)
{
    (void) self;
    return acc * 3ULL + x;
}

__attribute__((noinline))
static uint64_t op_shift(const DispatchOp *self, uint64_t acc, uint64_t x)
{
    (void) self;
    return (acc ^ (acc >> 5)) + x;
}

int main(void)
{
    static const DispatchVtable vt0 = { op_add };
    static const DispatchVtable vt1 = { op_xor };
    static const DispatchVtable vt2 = { op_mul };
    static const DispatchVtable vt3 = { op_shift };
    DispatchOp o0 = { &vt0 }, o1 = { &vt1 }, o2 = { &vt2 }, o3 = { &vt3 };
    DispatchOp * volatile ops[4] = { &o0, &o1, &o2, &o3 };

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 1ULL;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        const DispatchOp *op = ops[i & 3u];
        acc = (*(*op).vtable).apply(op, acc, (uint64_t) i);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
