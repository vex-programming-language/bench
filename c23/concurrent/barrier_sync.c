/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/BarrierSyncBench.vex (25k phases).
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

static _Atomic uint64_t g_arrived = 0;
static _Atomic uint64_t g_epoch = 0;
static _Atomic uint64_t g_phase_sum = 0;

static void *worker(void *arg)
{
    (void) arg;
    uint64_t local = 0;
    for (uint32_t step = 0u; step < 25000u; step++) {
        uint64_t my_epoch = (uint64_t) step;
        for (uint32_t k = 0u; k < 10u; k++) {
            local += (uint64_t) ((step + k) & 7u);
        }
        uint64_t ord = atomic_fetch_add_explicit(&g_arrived, 1ULL, memory_order_acq_rel);
        if (ord == 3ULL) {
            atomic_store_explicit(&g_arrived, 0ULL, memory_order_relaxed);
            atomic_store_explicit(&g_epoch, my_epoch + 1ULL, memory_order_release);
        } else {
            while (atomic_load_explicit(&g_epoch, memory_order_acquire) <= my_epoch) {}
        }
    }
    atomic_fetch_add_explicit(&g_phase_sum, local, memory_order_acq_rel);
    return nullptr;
}

int main(void)
{
    atomic_store(&g_arrived, 0ULL);
    atomic_store(&g_epoch, 0ULL);
    atomic_store(&g_phase_sum, 0ULL);

    uint64_t t0 = monotonic_nanos();
    pthread_t th[4];
    for (int i = 0; i < 4; i++) { pthread_create(&th[i], nullptr, worker, nullptr); }
    for (int i = 0; i < 4; i++) { pthread_join(th[i], nullptr); }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t total = atomic_load(&g_phase_sum);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return 0;
}
