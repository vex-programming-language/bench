/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/vex/string/GrepScanBench.vex.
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

static uint64_t grep_pass(const uint8_t *buf, uint32_t n, const uint8_t *needle, uint32_t m)
{
    if (m == 0u || n < m) {
        return 0;
    }
    uint8_t first = needle[0];
    uint8_t last = needle[m - 1u];
    uint64_t line_num = 1;
    uint32_t line_start = 0;
    uint64_t acc = 0;
    uint32_t i = 0;
    while (i < n) {
        uint32_t end = i;
        while (end < n && buf[end] != 10u) {
            end++;
        }
        if (end >= line_start + m) {
            uint32_t lim = end - m + 1u;
            uint32_t p = line_start;
            while (p < lim) {
                if (buf[p] == first && buf[p + m - 1u] == last) {
                    bool eq = true;
                    for (uint32_t k = 1u; k < m - 1u; k++) {
                        if (buf[p + k] != needle[k]) {
                            eq = false;
                            break;
                        }
                    }
                    if (eq) {
                        uint32_t col = p - line_start;
                        uint64_t code = 0;
                        if (p + m + 3u < end) {
                            code = ((uint64_t) buf[p + m] << 24u) |
                                   ((uint64_t) buf[p + m + 1u] << 16u) |
                                   ((uint64_t) buf[p + m + 2u] << 8u) |
                                   (uint64_t) buf[p + m + 3u];
                        }
                        acc += line_num * 31ULL + (uint64_t) col + code;
                        break;
                    }
                }
                p++;
            }
        }
        line_num++;
        i = end + 1u;
        line_start = i;
    }
    return acc;
}

int main(void)
{
    const uint32_t lines = 32768u;
    const uint32_t line_len = 64u;
    const uint32_t total = lines * line_len;
    uint8_t *buf = (uint8_t *) malloc(total);
    if (!buf) {
        return 1;
    }
    const uint8_t needle[11] = { 69, 82, 82, 79, 82, 95, 67, 79, 68, 69, 58 };

    for (uint32_t ln = 0; ln < lines; ln++) {
        uint32_t base = ln * line_len;
        for (uint32_t c = 0; c < line_len - 1u; c++) {
            buf[base + c] = (uint8_t) (97u + ((ln + c * 7u) % 26u));
        }
        buf[base + line_len - 1u] = 10u;
        uint32_t pos = base + 12u + (ln & 15u);
        if (ln % 17u == 0u) {
            for (uint32_t k = 0; k < 11u; k++) {
                buf[pos + k] = needle[k];
            }
            buf[pos + 11u] = (uint8_t) (48u + ((ln / 17u) % 10u));
            buf[pos + 12u] = (uint8_t) (48u + ((ln / 170u) % 10u));
            buf[pos + 13u] = (uint8_t) (48u + ((ln / 1700u) % 10u));
            buf[pos + 14u] = (uint8_t) (48u + (ln & 7u));
        } else if (ln % 17u == 5u) {
            for (uint32_t k = 0; k < 11u; k++) {
                buf[pos + k] = needle[k];
            }
            buf[pos + 9u] = 88u;
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    for (uint32_t pass = 0; pass < 4u; pass++) {
        acc ^= (grep_pass(buf, total, needle, 11u) + (uint64_t) pass * 17ULL);
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) acc);
    return 0;
}
