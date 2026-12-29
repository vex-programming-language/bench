/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/concurrent/AtomicBench.vex.
 */

#include <pthread.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

static _Atomic uint64_t g_shared_counter = 0;

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static void *worker_fn(void *unused)
{
    (void) unused;
    for (uint32_t i = 0; i < 250000u; i++) {
        atomic_fetch_add_explicit(&g_shared_counter, 1ULL, memory_order_seq_cst);
    }
    return nullptr;
}

int main(void)
{
    atomic_store_explicit(&g_shared_counter, 0ULL, memory_order_seq_cst);
    uint64_t t0 = monotonic_nanos();

    pthread_t threads[4];
    for (int i = 0; i < 4; i++) {
        pthread_create(&threads[i], nullptr, worker_fn, nullptr);
    }
    for (int i = 0; i < 4; i++) {
        pthread_join(threads[i], nullptr);
    }

    uint64_t elapsed_ns = monotonic_nanos() - t0;
    uint64_t total = atomic_load_explicit(&g_shared_counter, memory_order_seq_cst);

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return total == 1000000ULL ? 0 : 1;
}
