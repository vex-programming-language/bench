/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/concurrent/ThreadParallelBench.vex.
 */

#include <pthread.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

static _Atomic uint64_t g_shards[4];

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static uint64_t run_work(uint64_t seed)
{
    uint64_t x = seed;
    for (uint32_t i = 0; i < 2000000u; i++) {
        x = (x * 6364136223846793005ULL + 1442695040888963407ULL) ^ (uint64_t) i;
    }
    return x;
}

static void *worker_fn(void *arg)
{
    uintptr_t idx = (uintptr_t) arg;
    uint64_t seed = (idx + 1u) * 101ULL;
    atomic_store_explicit(&g_shards[idx], run_work(seed), memory_order_release);
    return nullptr;
}

int main(void)
{
    for (uintptr_t i = 0; i < 4u; i++) {
        atomic_store_explicit(&g_shards[i], 0ULL, memory_order_relaxed);
    }

    uint64_t t0 = monotonic_nanos();
    pthread_t threads[4];
    for (uintptr_t i = 0; i < 4u; i++) {
        pthread_create(&threads[i], nullptr, worker_fn, (void *) i);
    }
    for (uintptr_t i = 0; i < 4u; i++) {
        pthread_join(threads[i], nullptr);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t s0 = atomic_load_explicit(&g_shards[0], memory_order_acquire);
    uint64_t s1 = atomic_load_explicit(&g_shards[1], memory_order_acquire);
    uint64_t s2 = atomic_load_explicit(&g_shards[2], memory_order_acquire);
    uint64_t s3 = atomic_load_explicit(&g_shards[3], memory_order_acquire);
    uint64_t check = s0 ^ s1 ^ s2 ^ s3;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return (s0 != 0ULL && s1 != 0ULL && s2 != 0ULL && s3 != 0ULL) ? 0 : 1;
}
