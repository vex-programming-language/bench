/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 counterpart to bench/vex/parse/JsonScanBench.vex (1M JSON bytes).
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
    const char *tile = "{\"id\":1234,\"v\":\"abcd\"}, \n";
    for (uint32_t p = 0; p + 25u <= n; p += 25u) {
        for (uint32_t k = 0; k < 25u; k++) {
            buf[p + k] = (uint8_t) tile[k];
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t tokens = 0;
    uint64_t str_bytes = 0;
    uint64_t num_sum = 0;
    uint32_t i = 0;
    while (i < n) {
        uint8_t c = buf[i];
        if (c == 34u) {
            tokens++;
            i++;
            while (i < n && buf[i] != 34u) {
                str_bytes += (uint64_t) buf[i];
                i++;
            }
            if (i < n) {
                i++;
            }
        } else if (c >= 48u && c <= 57u) {
            tokens++;
            uint64_t val = 0;
            while (i < n && buf[i] >= 48u && buf[i] <= 57u) {
                val = val * 10ULL + (uint64_t) (buf[i] - 48u);
                i++;
            }
            num_sum += val;
        } else if (c == 123u || c == 125u || c == 58u || c == 44u) {
            tokens++;
            i++;
        } else {
            i++;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(buf);
    uint64_t check = num_sum ^ (tokens * 257ULL) ^ str_bytes;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return 0;
}
