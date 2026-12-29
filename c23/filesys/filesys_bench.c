/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/filesys/FilesysBench.vex.
 */

#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

int main(void)
{
    const char *path = "/tmp/vex_bench_fs_c23.bin";
    const size_t chunk_size = 262144u;
    uint8_t *payload = (uint8_t *) malloc(chunk_size);
    if (!payload) {
        return 1;
    }
    for (size_t i = 0; i < chunk_size; i++) {
        payload[i] = (uint8_t) ((i * 31u + 17u) & 255u);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t total_bytes = 0;
    bool write_ok = true;
    for (uint32_t iter = 0; iter < 64u; iter++) {
        FILE *wf = fopen(path, "wb");
        if (!wf || fwrite(payload, 1u, chunk_size, wf) != chunk_size) {
            if (wf) {
                fclose(wf);
            }
            write_ok = false;
            break;
        }
        fclose(wf);

        struct stat st;
        if (stat(path, &st) != 0) {
            write_ok = false;
            break;
        }
        size_t sz = (size_t) st.st_size;
        uint8_t *read_back = (uint8_t *) malloc(sz);
        if (!read_back) {
            write_ok = false;
            break;
        }
        FILE *rf = fopen(path, "rb");
        size_t got = rf ? fread(read_back, 1u, sz, rf) : 0u;
        if (rf) {
            fclose(rf);
        }
        total_bytes += (uint64_t) sz + (uint64_t) got;
        free(read_back);
    }
    unlink(path);
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    free(payload);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) total_bytes);
    return (write_ok && total_bytes == 33554432ULL) ? 0 : 1;
}
