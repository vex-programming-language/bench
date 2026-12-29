/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/CsvParseBench.vex (1M CSV bytes).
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
    const uint32_t n = 1000000u;
    uint8_t *buf = (uint8_t *) malloc(n);
    const char *row = "12345,6789,42,90123\n";
    for (uint32_t p = 0; p + 20u <= n; p += 20u) {
        for (uint32_t k = 0; k < 20u; k++) {
            buf[p + k] = (uint8_t) row[k];
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t sum = 0;
    uint64_t rows = 0;
    uint64_t field = 0;
    uint32_t col = 0;
    for (uint32_t i = 0; i < n; i++) {
        uint8_t c = buf[i];
        if (c >= 48u && c <= 57u) {
            field = field * 10ULL + (uint64_t) (c - 48u);
        } else if (c == 44u) {
            sum += field * (uint64_t) (col + 1u);
            field = 0;
            col++;
        } else if (c == 10u) {
            sum += field * (uint64_t) (col + 1u);
            field = 0;
            col = 0;
            rows++;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    uint64_t check = sum ^ (rows * 17ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
