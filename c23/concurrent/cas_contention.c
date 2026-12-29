/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/CasContentionBench.vex (1M RMWs).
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

static _Atomic uint64_t g_shared_sum = 0;

static void *worker(void *arg)
{
    (void) arg;
    for (uint32_t i = 0u; i < 250000u; i++) {
        atomic_fetch_add_explicit(&g_shared_sum, (uint64_t) ((i & 3u) + 1u), memory_order_seq_cst);
    }
    return nullptr;
}

int main(void)
{
    atomic_store(&g_shared_sum, 0ULL);
    uint64_t t0 = monotonic_nanos();
    pthread_t th[4];
    for (int i = 0; i < 4; i++) {
        pthread_create(&th[i], nullptr, worker, nullptr);
    }
    for (int i = 0; i < 4; i++) {
        pthread_join(th[i], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;
    uint64_t total = atomic_load(&g_shared_sum);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return total == 2500000ULL ? 0 : 1;
}
