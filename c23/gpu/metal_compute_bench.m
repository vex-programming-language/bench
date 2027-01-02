/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Objective-C Metal head-to-head counterpart to bench/vex/gpu/MetalComputeBench.vex.
 * Compiles with: clang -O2 -fobjc-arc -framework Metal -framework Foundation
 */

#import <Foundation/Foundation.h>
#import <Metal/Metal.h>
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

static const char *kMetalSrc =
    "#include <metal_stdlib>\n"
    "using namespace metal;\n"
    "kernel void compute_shade(device const float *a [[buffer(0)]],\n"
    "                          device const float *b [[buffer(1)]],\n"
    "                          device float *out [[buffer(2)]],\n"
    "                          constant float &gain [[buffer(3)]],\n"
    "                          uint gid [[thread_position_in_grid]]) {\n"
    "    float x = a[gid] * gain + b[gid];\n"
    "    float y = x * 0.75f + 0.25f;\n"
    "    float z = y * y * 0.125f + x * 0.5f;\n"
    "    out[gid] = z;\n"
    "}\n";

int main(void)
{
    @autoreleasepool {
        const uint32_t count = 1048576u;
        const float gain = 1.25f;
        size_t byteLen = (size_t) count * sizeof(float);

        uint64_t initT0 = monotonic_nanos();
        id<MTLDevice> dev = MTLCreateSystemDefaultDevice();
        id<MTLCommandQueue> queue = dev ? [dev newCommandQueue] : nil;
        id<MTLComputePipelineState> pipe = nil;
        if (dev && queue) {
            NSError *err = nil;
            NSString *src = [NSString stringWithUTF8String:kMetalSrc];
            id<MTLLibrary> lib = [dev newLibraryWithSource:src options:nil error:&err];
            id<MTLFunction> fnObj = lib ? [lib newFunctionWithName:@"compute_shade"] : nil;
            if (fnObj) {
                pipe = [dev newComputePipelineStateWithFunction:fnObj error:&err];
            }
        }
        uint64_t initNs = monotonic_nanos() - initT0;

        float *a = NULL;
        float *b = NULL;
        float *out = NULL;
        id<MTLBuffer> bufA = nil;
        id<MTLBuffer> bufB = nil;
        id<MTLBuffer> bufOut = nil;

        if (pipe) {
            bufA = [dev newBufferWithLength:byteLen options:MTLResourceStorageModeShared];
            bufB = [dev newBufferWithLength:byteLen options:MTLResourceStorageModeShared];
            bufOut = [dev newBufferWithLength:byteLen options:MTLResourceStorageModeShared];
            a = (float *) [bufA contents];
            b = (float *) [bufB contents];
            out = (float *) [bufOut contents];
        } else {
            a = (float *) malloc(byteLen);
            b = (float *) malloc(byteLen);
            out = (float *) malloc(byteLen);
        }

        for (uint32_t i = 0; i < count; i++) {
            a[i] = (float) (i & 255u) * 0.03125f;
            b[i] = (float) ((i + 37u) & 255u) * 0.015625f;
            out[i] = 0.0f;
        }

        uint64_t t0 = monotonic_nanos();
        if (pipe) {
            NSUInteger tg = [pipe maxTotalThreadsPerThreadgroup];
            if (tg > 256u) {
                tg = 256u;
            }
            for (uint32_t frame = 0; frame < 32u; frame++) {
                id<MTLCommandBuffer> cmd = [queue commandBuffer];
                id<MTLComputeCommandEncoder> enc = [cmd computeCommandEncoder];
                [enc setComputePipelineState:pipe];
                [enc setBuffer:bufA offset:0 atIndex:0];
                [enc setBuffer:bufB offset:0 atIndex:1];
                [enc setBuffer:bufOut offset:0 atIndex:2];
                [enc setBytes:&gain length:sizeof(float) atIndex:3];
                [enc dispatchThreads:MTLSizeMake(count, 1, 1)
                    threadsPerThreadgroup:MTLSizeMake(tg, 1, 1)];
                [enc endEncoding];
                [cmd commit];
                [cmd waitUntilCompleted];
            }
        } else {
            for (uint32_t frame = 0; frame < 32u; frame++) {
                for (uint32_t gid = 0; gid < count; gid++) {
                    float x = a[gid] * gain + b[gid];
                    float y = x * 0.75f + 0.25f;
                    float z = y * y * 0.125f + x * 0.5f;
                    out[gid] = z;
                }
            }
        }
        uint64_t elapsedNs = monotonic_nanos() - t0;

        int64_t checksum = 0;
        for (uint32_t i = 0; i < count; i++) {
            checksum += (int64_t) (out[i] * 32.0f);
        }

        if (getenv("METAL_BENCH_TRACE")) {
            fprintf(stderr, "[objc-metal] backend=%s cold_init_ms=%.3f\n",
                    pipe ? "Metal-GPU" : "CPU-fallback", (double) initNs / 1e6);
        }
        if (!pipe) {
            free(a);
            free(b);
            free(out);
        }
        printf("%llu\n%lld\n", (unsigned long long) elapsedNs, (long long) checksum);
        return 0;
    }
}
