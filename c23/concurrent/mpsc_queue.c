/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/MpscQueueBench.vex (1M MPSC msgs).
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

static _Atomic uint64_t g_full[4];
static _Atomic uint64_t g_val[4];
static _Atomic uint64_t g_out_sum = 0;

static void *producer(void *arg)
{
    int lane = *(int *) arg;
    for (uint32_t i = 0u; i < 250000u; i++) {
        while (atomic_load_explicit(&g_full[lane], memory_order_acquire) != 0ULL) {}
        atomic_store_explicit(&g_val[lane], (uint64_t) i + 1ULL, memory_order_relaxed);
        atomic_store_explicit(&g_full[lane], 1ULL, memory_order_release);
    }
    return nullptr;
}

static void *consumer(void *arg)
{
    (void) arg;
    uint64_t acc = 0;
    uint32_t received = 0u;
    while (received < 1000000u) {
        for (int lane = 0; lane < 4; lane++) {
            if (atomic_load_explicit(&g_full[lane], memory_order_acquire) != 0ULL) {
                acc += atomic_load_explicit(&g_val[lane], memory_order_relaxed);
                atomic_store_explicit(&g_full[lane], 0ULL, memory_order_release);
                received++;
            }
        }
    }
    atomic_store_explicit(&g_out_sum, acc, memory_order_release);
    return nullptr;
}

int main(void)
{
    for (int i = 0; i < 4; i++) { atomic_store(&g_full[i], 0ULL); }
    atomic_store(&g_out_sum, 0ULL);
    int ids[4] = {0, 1, 2, 3};

    uint64_t t0 = monotonic_nanos();
    pthread_t p[4], c;
    for (int i = 0; i < 4; i++) { pthread_create(&p[i], nullptr, producer, &ids[i]); }
    pthread_create(&c, nullptr, consumer, nullptr);
    for (int i = 0; i < 4; i++) { pthread_join(p[i], nullptr); }
    pthread_join(c, nullptr);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t total = atomic_load(&g_out_sum);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return total == 125000500000ULL ? 0 : 1;
}
