/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Objective-C Metal head-to-head counterpart to bench/vex/gpu/MetalFragmentBench.vex.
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

typedef struct FragParams {
    uint32_t width;
    uint32_t height;
    uint32_t frameIdx;
    uint32_t pad;
} FragParams;

static const char *kMetalSrc =
    "#include <metal_stdlib>\n"
    "using namespace metal;\n"
    "struct FragParams { uint width; uint height; uint frameIdx; uint pad; };\n"
    "kernel void frag_shade(device uint *fb [[buffer(0)]],\n"
    "                       constant FragParams &p [[buffer(1)]],\n"
    "                       uint gid [[thread_position_in_grid]]) {\n"
    "    uint x = gid & 511u;\n"
    "    uint y = gid >> 9u;\n"
    "    float u = (float) x * 0.001953125f;\n"
    "    float v = (float) y * 0.001953125f;\n"
    "    float shift = (float) p.frameIdx * 0.03125f;\n"
    "    float dx = u - 0.5f + shift * 0.25f;\n"
    "    float dy = v - 0.5f;\n"
    "    float d2 = dx * dx + dy * dy;\n"
    "    float light = 1.0f - d2 * 1.5f;\n"
    "    if (light < 0.0f) light = 0.0f;\n"
    "    if (light > 1.0f) light = 1.0f;\n"
    "    uint r = (uint) (u * light * 255.0f);\n"
    "    uint g = (uint) (v * light * 255.0f);\n"
    "    uint b = (uint) ((1.0f - u * 0.5f) * light * 255.0f);\n"
    "    fb[gid] = (r & 255u) | ((g & 255u) << 8u) | ((b & 255u) << 16u) | 0xFF000000u;\n"
    "}\n";

int main(void)
{
    @autoreleasepool {
        const uint32_t width = 512u;
        const uint32_t height = 512u;
        const uint32_t pixels = width * height;
        size_t byteLen = (size_t) pixels * sizeof(uint32_t);

        uint64_t initT0 = monotonic_nanos();
        id<MTLDevice> dev = MTLCreateSystemDefaultDevice();
        id<MTLCommandQueue> queue = dev ? [dev newCommandQueue] : nil;
        id<MTLComputePipelineState> pipe = nil;
        if (dev && queue) {
            NSError *err = nil;
            NSString *src = [NSString stringWithUTF8String:kMetalSrc];
            id<MTLLibrary> lib = [dev newLibraryWithSource:src options:nil error:&err];
            id<MTLFunction> fnObj = lib ? [lib newFunctionWithName:@"frag_shade"] : nil;
            if (fnObj) {
                pipe = [dev newComputePipelineStateWithFunction:fnObj error:&err];
            }
        }
        uint64_t initNs = monotonic_nanos() - initT0;

        uint32_t *fb = NULL;
        id<MTLBuffer> bufFb = nil;
        if (pipe) {
            bufFb = [dev newBufferWithLength:byteLen options:MTLResourceStorageModeShared];
            fb = (uint32_t *) [bufFb contents];
        } else {
            fb = (uint32_t *) calloc(pixels, sizeof(uint32_t));
        }

        uint64_t t0 = monotonic_nanos();
        if (pipe) {
            NSUInteger tg = [pipe maxTotalThreadsPerThreadgroup];
            if (tg > 256u) {
                tg = 256u;
            }
            for (uint32_t frame = 0; frame < 16u; frame++) {
                FragParams params = { width, height, frame, 0u };
                id<MTLCommandBuffer> cmd = [queue commandBuffer];
                id<MTLComputeCommandEncoder> enc = [cmd computeCommandEncoder];
                [enc setComputePipelineState:pipe];
                [enc setBuffer:bufFb offset:0 atIndex:0];
                [enc setBytes:&params length:sizeof(FragParams) atIndex:1];
                [enc dispatchThreads:MTLSizeMake(pixels, 1, 1)
                    threadsPerThreadgroup:MTLSizeMake(tg, 1, 1)];
                [enc endEncoding];
                [cmd commit];
                [cmd waitUntilCompleted];
            }
        } else {
            for (uint32_t frame = 0; frame < 16u; frame++) {
                for (uint32_t gid = 0; gid < pixels; gid++) {
                    uint32_t x = gid & 511u;
                    uint32_t y = gid >> 9u;
                    float u = (float) x * 0.001953125f;
                    float v = (float) y * 0.001953125f;
                    float shift = (float) frame * 0.03125f;
                    float dx = u - 0.5f + shift * 0.25f;
                    float dy = v - 0.5f;
                    float d2 = dx * dx + dy * dy;
                    float light = 1.0f - d2 * 1.5f;
                    if (light < 0.0f) {
                        light = 0.0f;
                    }
                    if (light > 1.0f) {
                        light = 1.0f;
                    }
                    uint32_t r = (uint32_t) (u * light * 255.0f);
                    uint32_t g = (uint32_t) (v * light * 255.0f);
                    uint32_t b = (uint32_t) ((1.0f - u * 0.5f) * light * 255.0f);
                    fb[gid] = (r & 255u) | ((g & 255u) << 8u) | ((b & 255u) << 16u) | 0xFF000000u;
                }
            }
        }
        uint64_t elapsedNs = monotonic_nanos() - t0;

        uint64_t checksum = 0;
        for (uint32_t i = 0; i < pixels; i++) {
            checksum += (uint64_t) (fb[i] & 0x00FFFFFFu);
        }

        if (getenv("METAL_BENCH_TRACE")) {
            fprintf(stderr, "[objc-metal] backend=%s cold_init_ms=%.3f\n",
                    pipe ? "Metal-GPU" : "CPU-fallback", (double) initNs / 1e6);
        }
        if (!pipe) {
            free(fb);
        }
        printf("%llu\n%llu\n", (unsigned long long) elapsedNs, (unsigned long long) checksum);
        return 0;
    }
}
