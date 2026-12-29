/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/FalseSharingBench.vex (1M ops).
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

static _Atomic uint64_t g_counters[4];

static void *worker(void *arg)
{
    int idx = *(int *) arg;
    for (uint32_t i = 0u; i < 250000u; i++) {
        atomic_fetch_add_explicit(&g_counters[idx], 1ULL, memory_order_seq_cst);
    }
    return nullptr;
}

int main(void)
{
    for (int i = 0; i < 4; i++) { atomic_store(&g_counters[i], 0ULL); }
    int ids[4] = {0, 1, 2, 3};
    uint64_t t0 = monotonic_nanos();
    pthread_t th[4];
    for (int i = 0; i < 4; i++) { pthread_create(&th[i], nullptr, worker, &ids[i]); }
    for (int i = 0; i < 4; i++) { pthread_join(th[i], nullptr); }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t total = atomic_load(&g_counters[0]) + atomic_load(&g_counters[1])
        + atomic_load(&g_counters[2]) + atomic_load(&g_counters[3]);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return total == 1000000ULL ? 0 : 1;
}
