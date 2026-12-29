/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/structures/LruCacheBench.vex (1M ops).
 */

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    const uint32_t cap = 4096u;
    const uint32_t key_space = 8192u;
    const uint32_t ops = 1000000u;
    const uint32_t none = 0xFFFFFFFFu;

    uint32_t *key_to_slot = (uint32_t *) calloc((size_t) key_space, sizeof(uint32_t));
    uint32_t *slot_key = (uint32_t *) calloc((size_t) cap, sizeof(uint32_t));
    uint64_t *slot_val = (uint64_t *) calloc((size_t) cap, sizeof(uint64_t));
    uint32_t *prev = (uint32_t *) malloc((size_t) cap * sizeof(uint32_t));
    uint32_t *next = (uint32_t *) malloc((size_t) cap * sizeof(uint32_t));
    for (uint32_t i = 0u; i < cap; i++) {
        prev[i] = none;
        next[i] = none;
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t head = none;
    uint32_t tail = none;
    uint32_t used = 0u;
    uint64_t hits = 0;
    uint64_t val_sum = 0;
    uint64_t state = 0x7F4A7C159E3779B9ULL;

    for (uint32_t op = 0u; op < ops; op++) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        uint32_t key = ((state & 3ULL) != 0ULL)
            ? (uint32_t) ((state >> 8) & 2047ULL)
            : (uint32_t) ((state >> 8) & 8191ULL);
        uint32_t enc = key_to_slot[key];
        if (enc != 0u) {
            uint32_t s = enc - 1u;
            hits++;
            val_sum += slot_val[s];
            if (s != head) {
                uint32_t p = prev[s];
                uint32_t nx = next[s];
                if (p != none) { next[p] = nx; }
                if (nx != none) { prev[nx] = p; } else { tail = p; }
                prev[s] = none;
                next[s] = head;
                if (head != none) { prev[head] = s; }
                head = s;
            }
        } else {
            uint32_t s = 0u;
            if (used < cap) {
                s = used++;
            } else {
                s = tail;
                key_to_slot[slot_key[s]] = 0u;
                uint32_t p = prev[s];
                tail = p;
                if (p != none) { next[p] = none; } else { head = none; }
            }
            slot_key[s] = key;
            slot_val[s] = (uint64_t) key * 131ULL + (uint64_t) op;
            key_to_slot[key] = s + 1u;
            prev[s] = none;
            next[s] = head;
            if (head != none) { prev[head] = s; } else { tail = s; }
            head = s;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    uint64_t check = val_sum ^ (hits * 1000003ULL) ^ ((uint64_t) head << 16) ^ (uint64_t) tail;
    free(key_to_slot);
    free(slot_key);
    free(slot_val);
    free(prev);
    free(next);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
