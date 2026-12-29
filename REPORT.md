# Vex vs C23 vs Rust vs Java -- Compiler & Emitter Diagnostic Report

- **Host**: `arm64` / `macOS-27.3-arm64-arm-64bit-Mach-O` | **Mode**: `release` | **Runs**: median of `5` (+1 warmup)
- **Parity**: `85/85` bit-for-bit exact across Vex, C23 (`clang -O2`), Rust (`rustc -O`), and OpenJDK (24 matched)
- **Overall Geomean** (parity-passing): **Vex/C23 = `1.04x`** | **Vex/Rust = `1.03x`** | **Vex/Java = `0.24x`** | **Geomean vs Baseline**: `0.71x`

## 1. Tier Scorecard

| Tier | Definition (vs C23) | Suites | Share |
| --- | --- | ---: | ---: |
| **WIN** | <= 1.05x (matches or beats clang -O2) | 36 | 42.4% |
| **CLOSE** | 1.05x -- 2.00x (solid codegen, minor overhead) | 40 | 47.1% |
| **WORK** | 2.00x -- 5.00x (clear emitter/optimizer gap) | 9 | 10.6% |
| **HOTSPOT** | > 5.00x (highest-ROI compiler target) | 0 | 0.0% |
| **FAIL** | Parity mismatch or runtime failure | 0 | 0.0% |

### Target Band Distribution

| Band | vs C23 (`-O2`) | vs Rust (`-O`) |
| --- | ---: | ---: |
| **Best** (`< 0.99x`, faster) | 33 (38.8%) | 29 (34.1%) |
| **Medium** (`0.99x -- 1.04x`, tie) | 2 (2.4%) | 5 (5.9%) |
| **Within Ceiling** (`1.04x -- 1.25x`) | 17 (20.0%) | 24 (28.2%) |
| **Over Ceiling** (`> 1.25x`) | 33 (38.8%) | 27 (31.8%) |

## 2. Category Rollup (Fastest-to-Slowest vs C23)

| Category | Suites | Parity | Geomean Vex/C23 | Geomean Vex/Rust | Best Suite | Worst Suite |
| --- | ---: | ---: | ---: | ---: | --- | --- |
| `io` | 1 | 1/1 | 0.06x | 0.09x | `ConsolePrintBench` (0.06x) | `ConsolePrintBench` (0.06x) |
| `alloc` | 3 | 3/3 | 0.32x | 0.31x | `AllocBench` (0.06x) | `ArenaBumpBench` (1.06x) |
| `filesys` | 1 | 1/1 | 0.42x | 1.44x | `FilesysBench` (0.42x) | `FilesysBench` (0.42x) |
| `time` | 1 | 1/1 | 0.70x | 1.12x | `TimeBench` (0.70x) | `TimeBench` (0.70x) |
| `concurrent` | 8 | 8/8 | 0.95x | 0.85x | `CasContentionBench` (0.54x) | `SpinLockBench` (1.42x) |
| `image` | 5 | 5/5 | 0.97x | 0.94x | `RgbToGrayBench` (0.62x) | `ImageBlendBench` (1.44x) |
| `string` | 2 | 2/2 | 0.98x | 0.80x | `Utf8DecodeBench` (0.85x) | `StringScanBench` (1.13x) |
| `math` | 14 | 14/14 | 0.99x | 1.02x | `BitOpsBench` (0.49x) | `AddBench` (1.59x) |
| `crypto` | 6 | 6/6 | 1.01x | 1.28x | `XxHashBench` (0.52x) | `AesRoundBench` (3.28x) |
| `graph` | 2 | 2/2 | 1.08x | 1.03x | `DijkstraBench` (0.92x) | `BfsBench` (1.26x) |
| `gpu` | 1 | 1/1 | 1.11x | 1.21x | `ShaderComputeBench` (1.11x) | `ShaderComputeBench` (1.11x) |
| `audio` | 2 | 2/2 | 1.12x | 1.43x | `BiquadFilterBench` (1.06x) | `FftAudioBench` (1.18x) |
| `discrete` | 5 | 5/5 | 1.14x | 1.04x | `DiscreteMandelbrotBench` (0.38x) | `DiscreteNBodyBench` (3.58x) |
| `structures` | 7 | 7/7 | 1.20x | 1.22x | `HashMapBench` (0.80x) | `BinarySearchBench` (2.29x) |
| `sort` | 3 | 3/3 | 1.25x | 0.99x | `QuickSortBench` (0.81x) | `MergeSortBench` (1.87x) |
| `lang` | 7 | 7/7 | 1.26x | 1.16x | `SwitchSparseBench` (0.75x) | `RecursionFibBench` (2.23x) |
| `buffer` | 5 | 5/5 | 1.38x | 1.24x | `RingBufferBench` (0.56x) | `MemcpyStrideBench` (2.36x) |
| `parse` | 9 | 9/9 | 1.42x | 1.31x | `CsvParseBench` (0.46x) | `Lz77Bench` (2.90x) |
| `cpu` | 1 | 1/1 | 1.99x | 1.43x | `BoundedSumBench` (1.99x) | `BoundedSumBench` (1.99x) |
| `geo` | 2 | 2/2 | 2.07x | 1.78x | `PointInPolyBench` (1.94x) | `BvhIntersectBench` (2.20x) |

## 3. Emitter & Compiler Action Queue (Suites > 1.50x vs C23 or FAIL)

| Subsystem | Suites | Geomean Vex/C23 | Top Targets |
| --- | ---: | ---: | --- |
| **Int Div/Mod & Bitwise** | 1 | 3.28x | `AesRoundBench` (3.28x) |
| **Discrete & Parallel** | 2 | 2.73x | `DiscreteNBodyBench` (3.58x), `DiscreteBlurBench` (2.08x) |
| **Memory, Bounds & LICM** | 10 | 2.09x | `Lz77Bench` (2.90x), `RegexMatchBench` (2.68x), `MemcpyStrideBench` (2.36x), `BinarySearchBench` (2.29x), `BvhIntersectBench` (2.20x) |
| **Calls, Inlining & RegAlloc** | 3 | 1.85x | `RecursionFibBench` (2.23x), `BoundsCheckBench` (1.81x), `VirtualDispatchBench` (1.57x) |
| **NEON / Auto-Vectorization** | 2 | 1.73x | `BoundedSumBench` (1.99x), `SoaVsAosBench` (1.51x) |
| **FP Intrinsics & Native f32** | 1 | 1.59x | `AddBench` (1.59x) |

## 4. Where Vex Already Wins (36 Suites <= 1.05x vs C23)

| Category | Benchmark | Vex ms | C23 ms | Rust ms | Vex/C23 | Vex/Rust | Workload |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `alloc` | `AllocBench` | 0.772 | 13.397 | 13.968 | **0.06x** | 0.06x | 1M heap object construct+mix+deconstruct cycles |
| `io` | `ConsolePrintBench` | 2.708 | 42.019 | 30.163 | **0.06x** | 0.09x | 1M stdout print calls (Console.print/fputs/print!) |
| `discrete` | `DiscreteMandelbrotBench` | 6.135 | 16.006 | 13.795 | **0.38x** | 0.44x | 1M Mandelbrot pixels (1000x1000, max 64 iter, f32) |
| `filesys` | `FilesysBench` | 32.790 | 78.852 | 22.695 | **0.42x** | 1.44x | 64 x 256 KiB write+stat+read (32 MiB) |
| `parse` | `CsvParseBench` | 1.122 | 2.422 | 5.876 | **0.46x** | 0.19x | 1M CSV bytes (50k 4-column numeric rows) |
| `math` | `BitOpsBench` | 0.518 | 1.065 | 0.938 | **0.49x** | 0.55x | 1M 64-bit popcnt + bswap + clz + ctz ops |
| `alloc` | `AllocEscapeBench` | 9.258 | 18.051 | 16.111 | **0.51x** | 0.57x | 1M escaping heap objects (100 x 10k live batches) |
| `crypto` | `XxHashBench` | 0.494 | 0.949 | 0.350 | **0.52x** | 1.41x | 1M u64 words 4-stripe XXH64 mixing |
| `concurrent` | `CasContentionBench` | 5.592 | 10.302 | 8.016 | **0.54x** | 0.70x | 4 OS threads x 250k non-unit atomic fetch-add |
| `buffer` | `RingBufferBench` | 0.210 | 0.376 | 0.260 | **0.56x** | 0.81x | 1M ring-buffer push + pop cycles (4096-slot) |
| `image` | `RgbToGrayBench` | 0.142 | 0.230 | 0.188 | **0.62x** | 0.76x | 1M RGB24 -> BT.601 grayscale pixels |
| `discrete` | `DiscreteParticleBench` | 0.440 | 0.706 | 0.738 | **0.62x** | 0.60x | 1M particle Euler+bounce updates (250k x 4 steps, f32) |
| `crypto` | `HashBench` | 5.458 | 8.532 | 7.061 | **0.64x** | 0.77x | 1M ChaCha20 ARX quarter rounds (32-bit rotl) |
| `concurrent` | `MpscQueueBench` | 79.653 | 114.859 | 140.092 | **0.69x** | 0.57x | 1M msgs 4-producer MPSC atomic fan-in |
| `time` | `TimeBench` | 22.166 | 31.774 | 19.870 | **0.70x** | 1.12x | 1M monotonic clock samples |
| `math` | `RaySphereBench` | 1.633 | 2.283 | 2.343 | **0.72x** | 0.70x | 1M analytic ray-sphere intersection tests (f64) |
| `image` | `BoxBlurBench` | 0.215 | 0.299 | 0.172 | **0.72x** | 1.25x | 1M px 3x3 integer box blur (1000x1000) |
| `crypto` | `Sha256Bench` | 4.729 | 6.431 | 4.317 | **0.74x** | 1.10x | 1M bytes FIPS 180-4 SHA-256 (15,625 blocks) |
| `lang` | `SwitchSparseBench` | 8.462 | 11.282 | 11.172 | **0.75x** | 0.76x | 1M sparse 12-arm wide-key switch dispatches |
| `math` | `FixedPointBench` | 2.738 | 3.459 | 3.884 | **0.79x** | 0.70x | 1M Q16.16 fixed-point MAC + clamp steps |
| `structures` | `HashMapBench` | 7.570 | 9.436 | 9.412 | **0.80x** | 0.80x | 1M open-addressing hash ops (500k put + 500k get) |
| `sort` | `QuickSortBench` | 63.111 | 78.152 | 75.756 | **0.81x** | 0.83x | 1M u64 iterative Hoare quicksort |
| `string` | `Utf8DecodeBench` | 0.540 | 0.639 | 0.876 | **0.85x** | 0.62x | 1M UTF-8 bytes decoded to Unicode scalar values |
| `structures` | `BloomFilterBench` | 2.288 | 2.707 | 2.221 | **0.85x** | 1.03x | 1M 3-hash Bloom filter ops (250k put + 750k get) |
| `math` | `SqrtBench` | 0.900 | 1.005 | 0.768 | **0.90x** | 1.17x | 1M sqrt(x) calls (f64) |
| `lang` | `ErrorPathBench` | 1.476 | 1.645 | 1.803 | **0.90x** | 0.82x | 1M checked calls (90% ok / 10% error sentinel) |
| `concurrent` | `AtomicBench` | 9.248 | 10.228 | 10.358 | **0.90x** | 0.89x | 4 OS threads x 250k atomic<u64>++ (1M total) |
| `graph` | `DijkstraBench` | 15.289 | 16.633 | 17.593 | **0.92x** | 0.87x | Dijkstra shortest paths (100k V / 1M weighted E) |
| `structures` | `UnionFindBench` | 6.558 | 7.064 | 7.674 | **0.93x** | 0.85x | 1M DSU ops (500k union + 500k find, 250k elems) |
| `math` | `IntDivModBench` | 1.806 | 1.919 | 1.642 | **0.94x** | 1.10x | 1M non-constant u64 div + mod pairs |
| `lang` | `SwitchDenseBench` | 8.758 | 8.974 | 8.525 | **0.98x** | 1.03x | 1M dense 16-arm contiguous switch dispatches |
| `math` | `MatrixBench` | 2.643 | 2.708 | 2.235 | **0.98x** | 1.18x | 1M 4x4 mat4*vec4 transforms (f32) |
| `parse` | `RleCompressBench` | 1.595 | 1.612 | 1.254 | **0.99x** | 1.27x | 1M bytes run-length encode + decode |
| `math` | `ExpLogBench` | 5.431 | 5.384 | 4.451 | **1.01x** | 1.22x | 1M exp(x) + log(1+x) pairs (f64) |
| `concurrent` | `FalseSharingBench` | 10.861 | 10.525 | 9.046 | **1.03x** | 1.20x | 4 OS threads x 250k adjacent-line atomic++ |
| `image` | `SobelEdgeBench` | 0.409 | 0.390 | 0.754 | **1.05x** | 0.54x | 1M px 3x3 Sobel edge detector (1000x1000) |

## 5. Master Table -- All 85 Benchmarks (Sorted Fastest-to-Slowest vs C23)

| # | Tier | Category | Benchmark | Vex ms | C23 ms | Rust ms | Java ms | Vex ns/op | Vex/C23 | Vex/Rust | Vex/Java | vs Base | Parity | Subsystem |
| ---: | --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |
| 1 | WIN | `alloc` | `AllocBench` | 0.772 | 13.397 | 13.968 | - | 0.77 | 0.06x | 0.06x | - | 0.43x | OK | Memory, Bounds & LICM |
| 2 | WIN | `io` | `ConsolePrintBench` | 2.708 | 42.019 | 30.163 | - | 2.71 | 0.06x | 0.09x | - | 0.57x | OK | Memory, Bounds & LICM |
| 3 | WIN | `discrete` | `DiscreteMandelbrotBench` | 6.135 | 16.006 | 13.795 | - | 6.13 | 0.38x | 0.44x | - | 0.35x | OK | Discrete & Parallel |
| 4 | WIN | `filesys` | `FilesysBench` | 32.790 | 78.852 | 22.695 | - | 0.98 | 0.42x | 1.44x | - | 0.71x | OK | Memory, Bounds & LICM |
| 5 | WIN | `parse` | `CsvParseBench` | 1.122 | 2.422 | 5.876 | 4.214 | 1.12 | 0.46x | 0.19x | 0.27x | 0.59x | OK | Memory, Bounds & LICM |
| 6 | WIN | `math` | `BitOpsBench` | 0.518 | 1.065 | 0.938 | - | 0.52 | 0.49x | 0.55x | - | 0.20x | OK | Int Div/Mod & Bitwise |
| 7 | WIN | `alloc` | `AllocEscapeBench` | 9.258 | 18.051 | 16.111 | - | 9.26 | 0.51x | 0.57x | - | 0.96x | OK | Memory, Bounds & LICM |
| 8 | WIN | `crypto` | `XxHashBench` | 0.494 | 0.949 | 0.350 | - | 0.49 | 0.52x | 1.41x | - | 0.47x | OK | Int Div/Mod & Bitwise |
| 9 | WIN | `concurrent` | `CasContentionBench` | 5.592 | 10.302 | 8.016 | - | 5.59 | 0.54x | 0.70x | - | 0.43x | OK | Atomics & Concurrency |
| 10 | WIN | `buffer` | `RingBufferBench` | 0.210 | 0.376 | 0.260 | 6.222 | 0.21 | 0.56x | 0.81x | 0.03x | 0.11x | OK | Memory, Bounds & LICM |
| 11 | WIN | `image` | `RgbToGrayBench` | 0.142 | 0.230 | 0.188 | 5.135 | 0.14 | 0.62x | 0.76x | 0.03x | 0.53x | OK | NEON / Auto-Vectorization |
| 12 | WIN | `discrete` | `DiscreteParticleBench` | 0.440 | 0.706 | 0.738 | - | 0.44 | 0.62x | 0.60x | - | 0.31x | OK | FP Intrinsics & Native f32 |
| 13 | WIN | `crypto` | `HashBench` | 5.458 | 8.532 | 7.061 | 14.716 | 5.46 | 0.64x | 0.77x | 0.37x | 0.73x | OK | Int Div/Mod & Bitwise |
| 14 | WIN | `concurrent` | `MpscQueueBench` | 79.653 | 114.859 | 140.092 | - | 79.65 | 0.69x | 0.57x | - | 0.90x | OK | Atomics & Concurrency |
| 15 | WIN | `time` | `TimeBench` | 22.166 | 31.774 | 19.870 | - | 22.17 | 0.70x | 1.12x | - | 1.46x | OK | Memory, Bounds & LICM |
| 16 | WIN | `math` | `RaySphereBench` | 1.633 | 2.283 | 2.343 | - | 1.63 | 0.72x | 0.70x | - | 0.47x | OK | FP Intrinsics & Native f32 |
| 17 | WIN | `image` | `BoxBlurBench` | 0.215 | 0.299 | 0.172 | 5.572 | 0.22 | 0.72x | 1.25x | 0.04x | 0.57x | OK | NEON / Auto-Vectorization |
| 18 | WIN | `crypto` | `Sha256Bench` | 4.729 | 6.431 | 4.317 | 26.334 | 4.73 | 0.74x | 1.10x | 0.18x | 0.60x | OK | Int Div/Mod & Bitwise |
| 19 | WIN | `lang` | `SwitchSparseBench` | 8.462 | 11.282 | 11.172 | - | 8.46 | 0.75x | 0.76x | - | 0.65x | OK | Calls, Inlining & RegAlloc |
| 20 | WIN | `math` | `FixedPointBench` | 2.738 | 3.459 | 3.884 | - | 2.74 | 0.79x | 0.70x | - | 0.61x | OK | FP Intrinsics & Native f32 |
| 21 | WIN | `structures` | `HashMapBench` | 7.570 | 9.436 | 9.412 | 22.917 | 7.57 | 0.80x | 0.80x | 0.33x | 0.89x | OK | Memory, Bounds & LICM |
| 22 | WIN | `sort` | `QuickSortBench` | 63.111 | 78.152 | 75.756 | 131.556 | 63.11 | 0.81x | 0.83x | 0.48x | 0.36x | OK | Memory, Bounds & LICM |
| 23 | WIN | `string` | `Utf8DecodeBench` | 0.540 | 0.639 | 0.876 | - | 0.54 | 0.85x | 0.62x | - | 0.63x | OK | Memory, Bounds & LICM |
| 24 | WIN | `structures` | `BloomFilterBench` | 2.288 | 2.707 | 2.221 | - | 2.29 | 0.85x | 1.03x | - | 0.45x | OK | Memory, Bounds & LICM |
| 25 | WIN | `math` | `SqrtBench` | 0.900 | 1.005 | 0.768 | 3.558 | 0.90 | 0.90x | 1.17x | 0.25x | 0.68x | OK | FP Intrinsics & Native f32 |
| 26 | WIN | `lang` | `ErrorPathBench` | 1.476 | 1.645 | 1.803 | - | 1.48 | 0.90x | 0.82x | - | 0.56x | OK | Calls, Inlining & RegAlloc |
| 27 | WIN | `concurrent` | `AtomicBench` | 9.248 | 10.228 | 10.358 | 24.476 | 9.25 | 0.90x | 0.89x | 0.38x | 1.26x | OK | Atomics & Concurrency |
| 28 | WIN | `graph` | `DijkstraBench` | 15.289 | 16.633 | 17.593 | - | 15.29 | 0.92x | 0.87x | - | 1.06x | OK | Memory, Bounds & LICM |
| 29 | WIN | `structures` | `UnionFindBench` | 6.558 | 7.064 | 7.674 | - | 6.56 | 0.93x | 0.85x | - | 0.69x | OK | Memory, Bounds & LICM |
| 30 | WIN | `math` | `IntDivModBench` | 1.806 | 1.919 | 1.642 | 5.253 | 1.81 | 0.94x | 1.10x | 0.34x | 0.98x | OK | Int Div/Mod & Bitwise |
| 31 | WIN | `lang` | `SwitchDenseBench` | 8.758 | 8.974 | 8.525 | 11.233 | 8.76 | 0.98x | 1.03x | 0.78x | 0.53x | OK | Calls, Inlining & RegAlloc |
| 32 | WIN | `math` | `MatrixBench` | 2.643 | 2.708 | 2.235 | - | 2.64 | 0.98x | 1.18x | - | 0.67x | OK | FP Intrinsics & Native f32 |
| 33 | WIN | `parse` | `RleCompressBench` | 1.595 | 1.612 | 1.254 | - | 1.60 | 0.99x | 1.27x | - | 0.75x | OK | Memory, Bounds & LICM |
| 34 | WIN | `math` | `ExpLogBench` | 5.431 | 5.384 | 4.451 | - | 5.43 | 1.01x | 1.22x | - | 0.72x | OK | FP Intrinsics & Native f32 |
| 35 | WIN | `concurrent` | `FalseSharingBench` | 10.861 | 10.525 | 9.046 | - | 10.86 | 1.03x | 1.20x | - | 1.03x | OK | Atomics & Concurrency |
| 36 | WIN | `image` | `SobelEdgeBench` | 0.409 | 0.390 | 0.754 | 10.755 | 0.41 | 1.05x | 0.54x | 0.04x | 0.65x | OK | NEON / Auto-Vectorization |
| 37 | CLOSE | `audio` | `BiquadFilterBench` | 4.978 | 4.707 | 4.181 | 5.801 | 4.98 | 1.06x | 1.19x | 0.86x | 1.02x | OK | NEON / Auto-Vectorization |
| 38 | CLOSE | `alloc` | `ArenaBumpBench` | 1.907 | 1.803 | 2.123 | 6.596 | 1.91 | 1.06x | 0.90x | 0.29x | 0.57x | OK | Memory, Bounds & LICM |
| 39 | CLOSE | `crypto` | `SipHashBench` | 4.317 | 4.045 | 3.981 | - | 4.32 | 1.07x | 1.08x | - | 0.51x | OK | Int Div/Mod & Bitwise |
| 40 | CLOSE | `discrete` | `DiscreteSaxpyBench` | 0.253 | 0.237 | 0.226 | - | 0.25 | 1.07x | 1.12x | - | 0.35x | OK | Discrete & Parallel |
| 41 | CLOSE | `concurrent` | `BarrierSyncBench` | 10.490 | 9.729 | 10.318 | - | 10.49 | 1.08x | 1.02x | - | 0.77x | OK | Atomics & Concurrency |
| 42 | CLOSE | `math` | `FmaBench` | 0.630 | 0.579 | 0.534 | - | 0.63 | 1.09x | 1.18x | - | 0.67x | OK | FP Intrinsics & Native f32 |
| 43 | CLOSE | `concurrent` | `SpscQueueBench` | 17.561 | 15.957 | 12.299 | - | 17.56 | 1.10x | 1.43x | - | 0.58x | OK | Atomics & Concurrency |
| 44 | CLOSE | `gpu` | `ShaderComputeBench` | 1.741 | 1.570 | 1.444 | - | 0.41 | 1.11x | 1.21x | - | 0.39x | OK | Discrete & Parallel |
| 45 | CLOSE | `concurrent` | `ThreadParallelBench` | 4.869 | 4.385 | 10.970 | - | 0.61 | 1.11x | 0.44x | - | 0.61x | OK | Atomics & Concurrency |
| 46 | CLOSE | `math` | `SinCosBench` | 5.751 | 5.165 | 5.022 | - | 5.75 | 1.11x | 1.15x | - | 0.74x | OK | FP Intrinsics & Native f32 |
| 47 | CLOSE | `math` | `Atan2Bench` | 7.880 | 7.003 | 7.204 | - | 7.88 | 1.13x | 1.09x | - | 0.62x | OK | FP Intrinsics & Native f32 |
| 48 | CLOSE | `string` | `StringScanBench` | 1.936 | 1.709 | 1.870 | 5.580 | 1.94 | 1.13x | 1.04x | 0.35x | 0.95x | OK | Memory, Bounds & LICM |
| 49 | CLOSE | `math` | `PowBench` | 8.033 | 6.892 | 7.453 | - | 8.03 | 1.17x | 1.08x | - | 0.83x | OK | FP Intrinsics & Native f32 |
| 50 | CLOSE | `audio` | `FftAudioBench` | 1.260 | 1.069 | 0.737 | - | 1.24 | 1.18x | 1.71x | - | 0.78x | OK | NEON / Auto-Vectorization |
| 51 | CLOSE | `lang` | `ClosureCallBench` | 1.844 | 1.559 | 1.366 | 5.395 | 1.84 | 1.18x | 1.35x | 0.34x | 0.75x | OK | Calls, Inlining & RegAlloc |
| 52 | CLOSE | `math` | `StatsBench` | 6.470 | 5.383 | 5.810 | - | 6.47 | 1.20x | 1.11x | - | 0.71x | OK | FP Intrinsics & Native f32 |
| 53 | CLOSE | `crypto` | `Crc32Bench` | 3.243 | 2.577 | 2.706 | 3.811 | 3.24 | 1.26x | 1.20x | 0.85x | 0.82x | OK | Int Div/Mod & Bitwise |
| 54 | CLOSE | `graph` | `BfsBench` | 2.102 | 1.670 | 1.731 | 4.053 | 2.10 | 1.26x | 1.21x | 0.52x | 0.47x | OK | Memory, Bounds & LICM |
| 55 | CLOSE | `structures` | `MinHeapBench` | 36.287 | 28.759 | 30.280 | - | 36.29 | 1.26x | 1.20x | - | 1.19x | OK | Memory, Bounds & LICM |
| 56 | CLOSE | `image` | `BilinearScaleBench` | 2.044 | 1.615 | 1.296 | - | 2.04 | 1.27x | 1.58x | - | 0.71x | OK | NEON / Auto-Vectorization |
| 57 | CLOSE | `math` | `ComplexFftBench` | 1.959 | 1.511 | 1.771 | - | 1.91 | 1.30x | 1.11x | - | 0.44x | OK | FP Intrinsics & Native f32 |
| 58 | CLOSE | `structures` | `LruCacheBench` | 4.104 | 3.162 | 3.014 | - | 4.10 | 1.30x | 1.36x | - | 0.85x | OK | Memory, Bounds & LICM |
| 59 | CLOSE | `sort` | `SortBench` | 5.191 | 3.968 | 4.509 | 24.078 | 5.19 | 1.31x | 1.15x | 0.22x | 0.60x | OK | Memory, Bounds & LICM |
| 60 | CLOSE | `parse` | `JsonScanBench` | 1.676 | 1.252 | 0.788 | - | 1.68 | 1.34x | 2.13x | - | 0.91x | OK | Memory, Bounds & LICM |
| 61 | CLOSE | `buffer` | `UnalignedReadBench` | 1.792 | 1.314 | 1.127 | - | 1.79 | 1.36x | 1.59x | - | 0.53x | OK | Memory, Bounds & LICM |
| 62 | CLOSE | `parse` | `Base64Bench` | 1.542 | 1.130 | 0.915 | - | 1.54 | 1.36x | 1.69x | - | 0.63x | OK | Memory, Bounds & LICM |
| 63 | CLOSE | `parse` | `IntToStrBench` | 31.033 | 21.895 | 17.492 | - | 31.03 | 1.42x | 1.77x | - | 1.52x | OK | Memory, Bounds & LICM |
| 64 | CLOSE | `concurrent` | `SpinLockBench` | 33.603 | 23.587 | 34.933 | - | 168.02 | 1.42x | 0.96x | - | 1.28x | OK | Atomics & Concurrency |
| 65 | CLOSE | `image` | `ImageBlendBench` | 1.744 | 1.215 | 1.937 | - | 1.74 | 1.44x | 0.90x | - | 0.50x | OK | NEON / Auto-Vectorization |
| 66 | CLOSE | `structures` | `TrieLookupBench` | 8.217 | 5.526 | 5.406 | - | 8.22 | 1.49x | 1.52x | - | 0.66x | OK | Memory, Bounds & LICM |
| 67 | CLOSE | `buffer` | `SoaVsAosBench` | 1.452 | 0.964 | 1.788 | - | 1.45 | 1.51x | 0.81x | - | 0.69x | OK | NEON / Auto-Vectorization |
| 68 | CLOSE | `parse` | `StrToIntBench` | 5.167 | 3.397 | 2.939 | - | 5.17 | 1.52x | 1.76x | - | 0.83x | OK | Memory, Bounds & LICM |
| 69 | CLOSE | `lang` | `VirtualDispatchBench` | 1.615 | 1.029 | 1.037 | - | 1.61 | 1.57x | 1.56x | - | 0.44x | OK | Calls, Inlining & RegAlloc |
| 70 | CLOSE | `math` | `AddBench` | 1.248 | 0.787 | 0.898 | 2.609 | 1.25 | 1.59x | 1.39x | 0.48x | 0.87x | OK | FP Intrinsics & Native f32 |
| 71 | CLOSE | `parse` | `HexEncodeBench` | 2.088 | 1.247 | 2.700 | - | 2.09 | 1.67x | 0.77x | - | 0.63x | OK | Memory, Bounds & LICM |
| 72 | CLOSE | `lang` | `BoundsCheckBench` | 0.192 | 0.106 | 0.177 | 4.430 | 0.19 | 1.81x | 1.08x | 0.04x | 0.92x | OK | Calls, Inlining & RegAlloc |
| 73 | CLOSE | `buffer` | `BufferBench` | 1.842 | 1.003 | 1.112 | - | 1.84 | 1.84x | 1.66x | - | 0.63x | OK | Memory, Bounds & LICM |
| 74 | CLOSE | `sort` | `MergeSortBench` | 143.857 | 77.117 | 141.180 | - | 143.86 | 1.87x | 1.02x | - | 1.84x | OK | Memory, Bounds & LICM |
| 75 | CLOSE | `geo` | `PointInPolyBench` | 24.820 | 12.780 | 13.391 | - | 24.82 | 1.94x | 1.85x | - | 1.10x | OK | Memory, Bounds & LICM |
| 76 | CLOSE | `cpu` | `BoundedSumBench` | 3.928 | 1.976 | 2.741 | 20.761 | 0.23 | 1.99x | 1.43x | 0.19x | 0.70x | OK | NEON / Auto-Vectorization |
| 77 | WORK | `discrete` | `DiscreteBlurBench` | 4.255 | 2.047 | 3.581 | - | 4.26 | 2.08x | 1.19x | - | 1.77x | OK | Discrete & Parallel |
| 78 | WORK | `geo` | `BvhIntersectBench` | 61.246 | 27.787 | 35.688 | - | 61.25 | 2.20x | 1.72x | - | 1.59x | OK | Memory, Bounds & LICM |
| 79 | WORK | `lang` | `RecursionFibBench` | 1.685 | 0.755 | 0.875 | 1.759 | 1.64 | 2.23x | 1.93x | 0.96x | 0.71x | OK | Calls, Inlining & RegAlloc |
| 80 | WORK | `structures` | `BinarySearchBench` | 141.814 | 61.899 | 60.325 | - | 141.81 | 2.29x | 2.35x | - | 1.28x | OK | Memory, Bounds & LICM |
| 81 | WORK | `buffer` | `MemcpyStrideBench` | 5.018 | 2.125 | 3.017 | - | 5.02 | 2.36x | 1.66x | - | 2.00x | OK | Memory, Bounds & LICM |
| 82 | WORK | `parse` | `RegexMatchBench` | 3.536 | 1.318 | 1.506 | - | 3.54 | 2.68x | 2.35x | - | 1.07x | OK | Memory, Bounds & LICM |
| 83 | WORK | `parse` | `Lz77Bench` | 1.385 | 0.477 | 0.617 | - | 1.38 | 2.90x | 2.24x | - | 0.92x | OK | Memory, Bounds & LICM |
| 84 | WORK | `crypto` | `AesRoundBench` | 16.299 | 4.969 | 5.694 | - | 16.30 | 3.28x | 2.86x | - | 0.76x | OK | Int Div/Mod & Bitwise |
| 85 | WORK | `discrete` | `DiscreteNBodyBench` | 2.387 | 0.666 | 0.707 | - | 2.39 | 3.58x | 3.38x | - | 3.41x | OK | Discrete & Parallel |
