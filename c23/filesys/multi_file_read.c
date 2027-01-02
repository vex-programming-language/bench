/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * C23 head-to-head counterpart to bench/vex/filesys/MultiFileReadBench.vex.
 */

#include <dirent.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

static uint64_t monotonic_nanos(void)
{
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t) ts.tv_sec * 1000000000ULL + (uint64_t) ts.tv_nsec;
}

static uint64_t fnv1a(const uint8_t *data, size_t len)
{
    uint64_t h = 14695981039346656037ULL;
    for (size_t i = 0; i < len; i++) {
        h = (h ^ (uint64_t) data[i]) * 1099511628211ULL;
    }
    return h;
}

int main(void)
{
    const char *root = "/tmp/vex_bench_mfr_c23";
    const char *dirs[4] = {
        "/tmp/vex_bench_mfr_c23/d0",
        "/tmp/vex_bench_mfr_c23/d1",
        "/tmp/vex_bench_mfr_c23/d2",
        "/tmp/vex_bench_mfr_c23/d3"
    };
    const size_t file_size = 16384u;
    uint8_t *buf = (uint8_t *) malloc(file_size);
    if (!buf) {
        return 1;
    }

    mkdir(root, 0755);
    bool ok = true;
    char path[256];
    for (uint32_t d = 0; d < 4u && ok; d++) {
        mkdir(dirs[d], 0755);
        for (uint32_t f = 0; f < 16u; f++) {
            uint32_t seed = d * 37u + f * 13u + 7u;
            for (size_t i = 0; i < file_size; i++) {
                buf[i] = (uint8_t) (((i * 31u + (size_t) seed) ^ (i >> 5u)) & 255u);
            }
            snprintf(path, sizeof(path), "%s/f%02u.bin", dirs[d], f);
            FILE *wf = fopen(path, "wb");
            if (!wf || fwrite(buf, 1u, file_size, wf) != file_size) {
                if (wf) {
                    fclose(wf);
                }
                ok = false;
                break;
            }
            fclose(wf);
        }
    }

    uint64_t t0 = monotonic_nanos();
    uint64_t total_files = 0;
    uint64_t total_bytes = 0;
    uint64_t xor_hash = 0;
    if (ok) {
        for (uint32_t round = 0; round < 8u; round++) {
            uint64_t round_xor = 0;
            for (uint32_t d = 0; d < 4u; d++) {
                DIR *dp = opendir(dirs[d]);
                if (!dp) {
                    ok = false;
                    break;
                }
                struct dirent *de = nullptr;
                while ((de = readdir(dp)) != nullptr) {
                    if (strcmp((*de).d_name, ".") == 0 || strcmp((*de).d_name, "..") == 0) {
                        continue;
                    }
                    snprintf(path, sizeof(path), "%s/%s", dirs[d], (*de).d_name);
                    struct stat st;
                    if (stat(path, &st) != 0) {
                        continue;
                    }
                    size_t sz = (size_t) st.st_size;
                    uint8_t *content = (uint8_t *) malloc(sz);
                    if (!content) {
                        continue;
                    }
                    FILE *rf = fopen(path, "rb");
                    size_t got = rf ? fread(content, 1u, sz, rf) : 0u;
                    if (rf) {
                        fclose(rf);
                    }
                    total_bytes += (uint64_t) got;
                    total_files += 1ULL;
                    round_xor ^= fnv1a(content, got);
                    free(content);
                }
                closedir(dp);
            }
            xor_hash += round_xor + (uint64_t) round;
        }
    }
    uint64_t elapsed_ns = monotonic_nanos() - t0;

    for (uint32_t d = 0; d < 4u; d++) {
        for (uint32_t f = 0; f < 16u; f++) {
            snprintf(path, sizeof(path), "%s/f%02u.bin", dirs[d], f);
            unlink(path);
        }
        rmdir(dirs[d]);
    }
    rmdir(root);
    free(buf);

    uint64_t check = xor_hash ^ total_bytes ^ (total_files * 1315423911ULL);
    printf("%llu\n%llu\n", (unsigned long long) elapsed_ns, (unsigned long long) check);
    return (ok && total_files == 512ULL && total_bytes == 8388608ULL) ? 0 : 1;
}
