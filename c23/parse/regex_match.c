/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/RegexMatchBench.vex (1M bytes DFA scan).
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

int main(void)
{
    const uint32_t n = 1000000u;
    uint8_t *buf = (uint8_t *) malloc(n);
    const char *tile = "foo_1 = 429 + bar2;\n";
    for (uint32_t p = 0; p + 20u <= n; p += 20u) {
        for (uint32_t k = 0; k < 20u; k++) {
            buf[p + k] = (uint8_t) tile[k];
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint32_t state = 0;
    uint64_t idents = 0;
    uint64_t nums = 0;
    uint64_t span_sum = 0;
    uint64_t cur_len = 0;
    for (uint32_t i = 0; i < n; i++) {
        uint8_t c = buf[i];
        bool is_alpha = (c >= 65u && c <= 90u) || (c >= 97u && c <= 122u) || c == 95u;
        bool is_digit = (c >= 48u && c <= 57u);
        switch (state) {
            case 0:
                if (is_alpha) {
                    state = 1u;
                    cur_len = 1ULL;
                } else if (is_digit) {
                    state = 2u;
                    cur_len = 1ULL;
                }
                break;
            case 1:
                if (is_alpha || is_digit) {
                    cur_len++;
                } else {
                    idents++;
                    span_sum += cur_len;
                    cur_len = 0;
                    state = 0;
                }
                break;
            case 2:
                if (is_digit) {
                    cur_len++;
                } else {
                    nums++;
                    span_sum += cur_len;
                    cur_len = 0;
                    if (is_alpha) {
                        state = 1u;
                        cur_len = 1ULL;
                    } else {
                        state = 0;
                    }
                }
                break;
            default:
                state = 0;
                break;
        }
    }
    if (state == 1u) {
        idents++;
        span_sum += cur_len;
    } else if (state == 2u) {
        nums++;
        span_sum += cur_len;
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    uint64_t check = (idents * 10007ULL) ^ (nums * 257ULL) ^ span_sum;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
