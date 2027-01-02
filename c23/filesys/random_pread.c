/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/vex/filesys/RandomPreadBench.vex.
 */

#include <fcntl.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <time.h>
#include <unistd.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static uint64_t sum_page(const uint8_t *page, uint32_t n)
{
    uint64_t s = 0;
    for (uint32_t i = 0; i < n; i++) {
        s += (uint64_t) page[i] * (uint64_t) ((i & 63u) + 1u);
    }
    return s;
}

int main(void)
{
    const char *path = "/tmp/vex_bench_rpread_c23.bin";
    const size_t page_size = 4096u;
    const uint32_t total_pages = 1024u;
    uint8_t *page = (uint8_t *) malloc(page_size);
    if (!page) {
        return 1;
    }

    bool ok = true;
    int wf = open(path, O_CREAT | O_TRUNC | O_WRONLY, 0644);
    if (wf < 0) {
        ok = false;
    } else {
        for (uint32_t p = 0; p < total_pages; p++) {
            for (size_t i = 0; i < page_size; i++) {
                page[i] = (uint8_t) (((i * 23u + (size_t) p * 11u + 5u) ^ (i >> 3u)) & 255u);
            }
            if (write(wf, page, page_size) != (ssize_t) page_size) {
                ok = false;
                break;
            }
        }
        close(wf);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t acc = 0;
    uint64_t total_bytes = 0;
    if (ok) {
        int rf = open(path, O_RDONLY);
        if (rf < 0) {
            ok = false;
        } else {
            uint64_t rng = 987654321ULL;
            for (uint32_t iter = 0; iter < 4096u; iter++) {
                rng = rng * 6364136223846793005ULL + 1442695040888963407ULL;
                uint64_t pg = (rng >> 32u) & 1023ULL;
                off_t off = (off_t) (pg * 4096ULL);
                ssize_t got = pread(rf, page, page_size, off);
                if (got != (ssize_t) page_size) {
                    ok = false;
                    break;
                }
                total_bytes += (uint64_t) got;
                acc += sum_page(page, 4096u);
            }
            close(rf);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    unlink(path);
    free(page);

    uint64_t check = acc ^ total_bytes;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return (ok && total_bytes == 16777216ULL) ? 0 : 1;
}
