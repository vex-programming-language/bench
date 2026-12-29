/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/SpinLockBench.vex (200k locks).
 */

#include <pthread.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static _Atomic uint64_t g_next_ticket = 0;
static _Atomic uint64_t g_serving = 0;
static uint64_t g_protected_count = 0;

static void *worker(void *arg)
{
    (void) arg;
    for (uint32_t i = 0u; i < 50000u; i++) {
        uint64_t ticket = atomic_fetch_add_explicit(&g_next_ticket, 1ULL, memory_order_acq_rel);
        while (atomic_load_explicit(&g_serving, memory_order_acquire) != ticket) {
        }
        g_protected_count++;
        atomic_fetch_add_explicit(&g_serving, 1ULL, memory_order_release);
    }
    return nullptr;
}

int main(void)
{
    atomic_store(&g_next_ticket, 0ULL);
    atomic_store(&g_serving, 0ULL);
    g_protected_count = 0;

    uint64_t t0 = monotonic_nanos();
    pthread_t th[4];
    for (int i = 0; i < 4; i++) { pthread_create(&th[i], nullptr, worker, nullptr); }
    for (int i = 0; i < 4; i++) { pthread_join(th[i], nullptr); }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) g_protected_count);
    return g_protected_count == 200000ULL ? 0 : 1;
}
