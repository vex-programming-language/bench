/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/string/StringScanBench.vex (1,000,000 bytes).
 */

#include <stdbool.h>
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

__attribute__((noinline))
static uint64_t scan_text(const uint8_t *text, uint32_t n)
{
    uint64_t hash = 14695981039346656037ULL;
    uint64_t words = 0;
    bool in_word = false;
    for (uint32_t i = 0; i < n; i++) {
        uint32_t ch = (uint32_t) text[i];
        if (ch == 32u || ch == 10u) {
            in_word = false;
        } else {
            if (!in_word) {
                words += 1ULL;
                in_word = true;
            }
            if (ch >= 65u && ch <= 90u) {
                ch += 32u;
            }
            hash = (hash ^ (uint64_t) ch) * 1099511628211ULL;
        }
    }
    return hash ^ words;
}

int main(void)
{
    const uint32_t n = 1000000u;
    uint8_t *text = (uint8_t *) malloc(n);
    if (!text) {
        return 1;
    }
    for (uint32_t i = 0; i < n; i++) {
        uint32_t m = i % 11u;
        if (m == 10u) {
            text[i] = 32u;
        } else if (m == 0u) {
            text[i] = (uint8_t) (65u + (i % 26u));
        } else {
            text[i] = (uint8_t) (97u + ((i * 7u) % 26u));
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t check = scan_text(text, n);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    free(text);
    return 0;
}
