/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/vex/buffer/StreamPipelineBench.vex.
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

static uint64_t transform_chunk(uint8_t *chunk, uint32_t n, uint32_t chunk_key)
{
    uint64_t acc = 0;
    uint32_t mask = chunk_key & 255u;
    for (uint32_t i = 0; i < n; i++) {
        uint32_t v = (((uint32_t) chunk[i] ^ mask) + 17u) & 255u;
        chunk[i] = (uint8_t) v;
        acc = acc * 31ULL + (uint64_t) v;
    }
    return acc;
}

int main(void)
{
    const char *in_path = "/tmp/vex_bench_pipe_in_c23.bin";
    const char *out_path = "/tmp/vex_bench_pipe_out_c23.bin";
    const size_t chunk_size = 65536u;
    const uint32_t chunks_per_round = 64u;
    uint8_t *chunk = (uint8_t *) malloc(chunk_size);
    if (!chunk) {
        return 1;
    }

    bool ok = true;
    int init_fd = open(in_path, O_CREAT | O_TRUNC | O_WRONLY, 0644);
    if (init_fd < 0) {
        ok = false;
    } else {
        for (uint32_t c = 0; c < chunks_per_round; c++) {
            for (size_t i = 0; i < chunk_size; i++) {
                chunk[i] = (uint8_t) (((i * 19u + (size_t) c * 7u + 3u) ^ (i >> 4u)) & 255u);
            }
            if (write(init_fd, chunk, chunk_size) != (ssize_t) chunk_size) {
                ok = false;
                break;
            }
        }
        close(init_fd);
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t total_acc = 0;
    uint64_t total_bytes = 0;
    if (ok) {
        for (uint32_t round = 0; round < 4u && ok; round++) {
            int rfd = open(in_path, O_RDONLY);
            int wfd = open(out_path, O_CREAT | O_TRUNC | O_WRONLY, 0644);
            if (rfd < 0 || wfd < 0) {
                if (rfd >= 0) {
                    close(rfd);
                }
                if (wfd >= 0) {
                    close(wfd);
                }
                ok = false;
                break;
            }
            uint32_t c_idx = 0;
            for (;;) {
                ssize_t got = read(rfd, chunk, chunk_size);
                if (got <= 0) {
                    break;
                }
                uint32_t n = (uint32_t) got;
                total_acc ^= transform_chunk(chunk, n, c_idx + round * 13u);
                if (write(wfd, chunk, (size_t) got) != got) {
                    ok = false;
                    break;
                }
                total_bytes += (uint64_t) got;
                c_idx++;
            }
            close(wfd);
            close(rfd);
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    unlink(in_path);
    unlink(out_path);
    free(chunk);

    uint64_t check = total_acc ^ total_bytes;
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return (ok && total_bytes == 16777216ULL) ? 0 : 1;
}
