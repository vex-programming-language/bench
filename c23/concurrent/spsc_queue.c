/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/concurrent/SpscQueueBench.vex (1M SPSC msgs).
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

static _Atomic uint64_t g_head = 0;
static _Atomic uint64_t g_tail = 0;
static _Atomic uint64_t g_slots[8];
static _Atomic uint64_t g_out_sum = 0;

static void *producer(void *arg)
{
    (void) arg;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        uint64_t t = atomic_load_explicit(&g_tail, memory_order_relaxed);
        while (t - atomic_load_explicit(&g_head, memory_order_acquire) >= 8ULL) {
        }
        atomic_store_explicit(&g_slots[t & 7ULL], (uint64_t) i + 1ULL, memory_order_relaxed);
        atomic_store_explicit(&g_tail, t + 1ULL, memory_order_release);
    }
    return nullptr;
}

static void *consumer(void *arg)
{
    (void) arg;
    uint64_t acc = 0;
    for (uint32_t i = 0u; i < 1000000u; i++) {
        uint64_t h = atomic_load_explicit(&g_head, memory_order_relaxed);
        while (atomic_load_explicit(&g_tail, memory_order_acquire) == h) {
        }
        acc += atomic_load_explicit(&g_slots[h & 7ULL], memory_order_relaxed);
        atomic_store_explicit(&g_head, h + 1ULL, memory_order_release);
    }
    atomic_store_explicit(&g_out_sum, acc, memory_order_release);
    return nullptr;
}

int main(void)
{
    atomic_store(&g_head, 0ULL);
    atomic_store(&g_tail, 0ULL);
    atomic_store(&g_out_sum, 0ULL);

    uint64_t t0 = monotonic_nanos();
    pthread_t p, c;
    pthread_create(&p, nullptr, producer, nullptr);
    pthread_create(&c, nullptr, consumer, nullptr);
    pthread_join(p, nullptr);
    pthread_join(c, nullptr);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t total = atomic_load(&g_out_sum);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total);
    return total == 500000500000ULL ? 0 : 1;
}
