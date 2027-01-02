# Vex vs C23 vs Rust vs Java -- Compiler & Emitter Diagnostic Report

- **As of**: `1798721348` (2026-12-31 20:49:08 PST / 2026-12-31 12:49:08 UTC)
- **Host**: `arm64` / `macOS-27.3.1-arm64-arm-64bit-Mach-O` | **Mode**: `release` | **Runs**: median of `5` (+1 warmup)
- **Parity**: `89/89` bit-for-bit exact across Vex, C23 (`clang -O2`), Rust (`rustc -O`), and OpenJDK (24 matched)
- **Overall Geomean** (parity-passing): **Vex/C23 = `2.06x`** | **Vex/Rust = `2.00x`** | **Vex/Java = `0.55x`** | **Geomean vs Baseline**: `0.84x`

> **Why Java (OpenJDK) Is Included**: Comparing Vex with Java is **not** about competing on speed -- Java is included because Vex shares its authoring philosophy (strict nominal types, clean classes, memory/type safety, and higher-level abstractness) while compiling down to a boring, fast, predictable native binary targeting C/Rust speed (`<= 1.05x`).

> **Backend Disclaimer (Vexembly / `vexm`)**: These numbers are compiled exclusively through the new **Vexembly (`vexm`)** IR and native ARM64 backend -- the legacy direct AST emitter has been completely removed. `vexm` is still actively being optimized after the zero-legacy cutover, so earlier pre-cutover snapshots (including `baseline.json`) reflect the retired legacy emitter while current numbers reflect the live `vexm` pipeline.

## 1. Tier Scorecard

| Tier | Definition (vs C23) | Suites | Share |
| --- | --- | ---: | ---: |
| **BEST CASE** | < 0.99x (beats clang -O2) | 12 | 13.5% |
| **MEDIUM** | 0.99x -- 1.05x (ties clang -O2 within target margin) | 7 | 7.9% |
| **WORST CASE** | 1.05x -- 1.25x (acceptable overhead ceiling) | 11 | 12.4% |
| **NEEDS WORK** | > 1.25x (optimization target) | 59 | 66.3% |
| **FAIL** | Parity mismatch or runtime failure | 0 | 0.0% |

### Target Band Distribution

| Band | vs C23 (`-O2`) | vs Rust (`-O`) |
| --- | ---: | ---: |
| **Best Case** (`< 0.99x`) | 12 (13.5%) | 12 (13.5%) |
| **Medium** (`0.99x -- 1.05x`) | 7 (7.9%) | 9 (10.1%) |
| **Worst Case** (`1.05x -- 1.25x`) | 11 (12.4%) | 10 (11.2%) |
| **Needs Work** (`> 1.25x`) | 59 (66.3%) | 58 (65.2%) |

## 2. Category Rollup (Fastest-to-Slowest vs C23)

| Category | Suites | Parity | Geomean Vex/C23 | Geomean Vex/Rust | Best Suite | Worst Suite |
| --- | ---: | ---: | ---: | ---: | --- | --- |
| `io` | 1 | 1/1 | 0.13x | 0.18x | `ConsolePrintBench` (0.13x) | `ConsolePrintBench` (0.13x) |
| `time` | 1 | 1/1 | 0.16x | 0.18x | `TimeBench` (0.16x) | `TimeBench` (0.16x) |
| `alloc` | 3 | 3/3 | 0.71x | 0.61x | `AllocBench` (0.36x) | `ArenaBumpBench` (1.09x) |
| `concurrent` | 8 | 8/8 | 1.08x | 1.00x | `SpscQueueBench` (0.90x) | `MpscQueueBench` (1.20x) |
| `filesys` | 3 | 3/3 | 1.32x | 1.37x | `FilesysBench` (0.99x) | `RandomPreadBench` (2.23x) |
| `audio` | 2 | 2/2 | 1.40x | 1.63x | `BiquadFilterBench` (0.87x) | `FftAudioBench` (2.26x) |
| `math` | 14 | 14/14 | 1.45x | 1.35x | `FixedPointBench` (0.66x) | `BitOpsBench` (4.16x) |
| `sort` | 3 | 3/3 | 1.93x | 1.72x | `QuickSortBench` (1.28x) | `SortBench` (2.58x) |
| `crypto` | 6 | 6/6 | 2.00x | 2.00x | `Crc32Bench` (0.95x) | `AesRoundBench` (6.03x) |
| `structures` | 7 | 7/7 | 2.23x | 2.17x | `HashMapBench` (1.58x) | `TrieLookupBench` (3.03x) |
| `lang` | 7 | 7/7 | 2.48x | 2.24x | `SwitchSparseBench` (0.78x) | `VirtualDispatchBench` (4.53x) |
| `graph` | 2 | 2/2 | 2.50x | 2.51x | `DijkstraBench` (2.39x) | `BfsBench` (2.63x) |
| `parse` | 9 | 9/9 | 2.93x | 2.95x | `CsvParseBench` (0.93x) | `StrToIntBench` (7.27x) |
| `string` | 3 | 3/3 | 3.10x | 2.97x | `StringScanBench` (1.94x) | `GrepScanBench` (4.51x) |
| `buffer` | 6 | 6/6 | 3.23x | 3.22x | `StreamPipelineBench` (1.19x) | `RingBufferBench` (11.21x) |
| `cpu` | 1 | 1/1 | 3.66x | 2.67x | `BoundedSumBench` (3.66x) | `BoundedSumBench` (3.66x) |
| `geo` | 2 | 2/2 | 3.91x | 3.95x | `PointInPolyBench` (3.84x) | `BvhIntersectBench` (3.98x) |
| `discrete` | 5 | 5/5 | 4.46x | 3.94x | `DiscreteSaxpyBench` (1.24x) | `DiscreteParticleBench` (16.52x) |
| `image` | 5 | 5/5 | 4.77x | 5.70x | `RgbToGrayBench` (1.01x) | `SobelEdgeBench` (12.24x) |
| `gpu` | 1 | 1/1 | 11.18x | 11.34x | `ShaderComputeBench` (11.18x) | `ShaderComputeBench` (11.18x) |

## 3. Emitter & Compiler Action Queue (Suites > 1.25x vs C23 or FAIL)

| Subsystem | Suites | Geomean Vex/C23 | Top Targets |
| --- | ---: | ---: | --- |
| **Discrete & Parallel** | 4 | 5.57x | `ShaderComputeBench` (11.18x), `DiscreteBlurBench` (5.68x), `DiscreteNBodyBench` (4.99x), `DiscreteMandelbrotBench` (3.04x) |
| **NEON / Auto-Vectorization** | 7 | 4.72x | `SobelEdgeBench` (12.24x), `BoxBlurBench` (10.68x), `ImageBlendBench` (4.81x), `BilinearScaleBench` (3.91x), `BoundedSumBench` (3.66x) |
| **Calls, Inlining & RegAlloc** | 5 | 3.64x | `VirtualDispatchBench` (4.53x), `ErrorPathBench` (4.47x), `ClosureCallBench` (4.09x), `BoundsCheckBench` (3.46x), `RecursionFibBench` (2.22x) |
| **Memory, Bounds & LICM** | 30 | 2.91x | `RingBufferBench` (11.21x), `StrToIntBench` (7.27x), `Lz77Bench` (6.37x), `MemcpyStrideBench` (5.70x), `RegexMatchBench` (5.15x) |
| **FP Intrinsics & Native f32** | 7 | 2.74x | `DiscreteParticleBench` (16.52x), `ComplexFftBench` (2.74x), `SqrtBench` (2.21x), `AddBench` (2.18x), `FmaBench` (2.11x) |
| **Int Div/Mod & Bitwise** | 6 | 2.56x | `AesRoundBench` (6.03x), `BitOpsBench` (4.16x), `Sha256Bench` (2.40x), `HashBench` (2.09x), `XxHashBench` (1.63x) |

## 4. Where Vex Matches or Beats C23 (19 Suites <= 1.05x vs C23)

| Category | Benchmark | Vex ms | C23 ms | Rust ms | Vex/C23 | Vex/Rust | Workload |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `io` | `ConsolePrintBench` | 2.834 | 22.603 | 15.831 | **0.13x** | 0.18x | 1M stdout print calls (Console.print/fputs/print!) |
| `time` | `TimeBench` | 3.595 | 23.044 | 19.639 | **0.16x** | 0.18x | 1M monotonic clock samples |
| `alloc` | `AllocBench` | 3.699 | 10.183 | 12.226 | **0.36x** | 0.30x | 1M heap object construct+mix+deconstruct cycles |
| `math` | `FixedPointBench` | 2.054 | 3.111 | 3.037 | **0.66x** | 0.68x | 1M Q16.16 fixed-point MAC + clamp steps |
| `math` | `Atan2Bench` | 4.689 | 6.720 | 6.682 | **0.70x** | 0.70x | 1M atan2(y, x) calls (f64) |
| `lang` | `SwitchSparseBench` | 9.443 | 12.030 | 12.008 | **0.78x** | 0.79x | 1M sparse 12-arm wide-key switch dispatches |
| `audio` | `BiquadFilterBench` | 3.406 | 3.931 | 3.307 | **0.87x** | 1.03x | 1M f64 samples Direct Form II biquad IIR filter |
| `alloc` | `AllocEscapeBench` | 11.444 | 12.774 | 14.769 | **0.90x** | 0.77x | 1M escaping heap objects (100 x 10k live batches) |
| `concurrent` | `SpscQueueBench` | 15.187 | 16.887 | 13.852 | **0.90x** | 1.10x | 1M msgs lock-free 8-slot SPSC ring buffer |
| `parse` | `CsvParseBench` | 1.759 | 1.897 | 1.678 | **0.93x** | 1.05x | 1M CSV bytes (50k 4-column numeric rows) |
| `math` | `PowBench` | 6.270 | 6.621 | 6.746 | **0.95x** | 0.93x | 1M pow(base, exp) calls (f64) |
| `crypto` | `Crc32Bench` | 2.570 | 2.692 | 2.475 | **0.95x** | 1.04x | 1M bytes table-driven IEEE 802.3 CRC-32 |
| `math` | `IntDivModBench` | 1.365 | 1.375 | 1.371 | **0.99x** | 1.00x | 1M non-constant u64 div + mod pairs |
| `filesys` | `FilesysBench` | 22.314 | 22.446 | 21.574 | **0.99x** | 1.03x | 64 x 256 KiB write+stat+read (32 MiB) |
| `math` | `SinCosBench` | 4.097 | 4.082 | 4.073 | **1.00x** | 1.01x | 1M sin(x) + cos(x) pairs (f64) |
| `image` | `RgbToGrayBench` | 0.106 | 0.105 | 0.108 | **1.01x** | 0.98x | 1M RGB24 -> BT.601 grayscale pixels |
| `concurrent` | `SpinLockBench` | 24.840 | 24.135 | 36.470 | **1.03x** | 0.68x | 4 OS threads x 50k FIFO ticket spinlocks |
| `filesys` | `MultiFileReadBench` | 26.822 | 26.028 | 24.151 | **1.03x** | 1.11x | 8 MiB multi-dir walk + 512 file reads + FNV-1a |
| `concurrent` | `CasContentionBench` | 11.420 | 10.938 | 10.227 | **1.04x** | 1.12x | 4 OS threads x 250k non-unit atomic fetch-add |

## 5. Master Table -- All 89 Benchmarks (Sorted Fastest-to-Slowest vs C23)

| # | Tier | Category | Benchmark | Vex ms | C23 ms | Rust ms | Java ms | Vex ns/op | Vex/C23 | Vex/Rust | Vex/Java | vs Base | Parity | Subsystem |
| ---: | --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |
| 1 | BEST CASE | `io` | `ConsolePrintBench` | 2.834 | 22.603 | 15.831 | - | 2.83 | 0.13x | 0.18x | - | 0.55x | OK | Memory, Bounds & LICM |
| 2 | BEST CASE | `time` | `TimeBench` | 3.595 | 23.044 | 19.639 | - | 3.59 | 0.16x | 0.18x | - | 0.24x | OK | Memory, Bounds & LICM |
| 3 | BEST CASE | `alloc` | `AllocBench` | 3.699 | 10.183 | 12.226 | - | 3.70 | 0.36x | 0.30x | - | 2.24x | OK | Memory, Bounds & LICM |
| 4 | BEST CASE | `math` | `FixedPointBench` | 2.054 | 3.111 | 3.037 | - | 2.05 | 0.66x | 0.68x | - | 1.22x | OK | FP Intrinsics & Native f32 |
| 5 | BEST CASE | `math` | `Atan2Bench` | 4.689 | 6.720 | 6.682 | - | 4.69 | 0.70x | 0.70x | - | 0.41x | OK | FP Intrinsics & Native f32 |
| 6 | BEST CASE | `lang` | `SwitchSparseBench` | 9.443 | 12.030 | 12.008 | - | 9.44 | 0.78x | 0.79x | - | 1.05x | OK | Calls, Inlining & RegAlloc |
| 7 | BEST CASE | `audio` | `BiquadFilterBench` | 3.406 | 3.931 | 3.307 | 3.917 | 3.41 | 0.87x | 1.03x | 0.87x | 1.06x | OK | NEON / Auto-Vectorization |
| 8 | BEST CASE | `alloc` | `AllocEscapeBench` | 11.444 | 12.774 | 14.769 | - | 11.44 | 0.90x | 0.77x | - | 0.43x | OK | Memory, Bounds & LICM |
| 9 | BEST CASE | `concurrent` | `SpscQueueBench` | 15.187 | 16.887 | 13.852 | - | 15.19 | 0.90x | 1.10x | - | 0.41x | OK | Atomics & Concurrency |
| 10 | BEST CASE | `parse` | `CsvParseBench` | 1.759 | 1.897 | 1.678 | 3.483 | 1.76 | 0.93x | 1.05x | 0.51x | 1.09x | OK | Memory, Bounds & LICM |
| 11 | BEST CASE | `math` | `PowBench` | 6.270 | 6.621 | 6.746 | - | 6.27 | 0.95x | 0.93x | - | 0.46x | OK | FP Intrinsics & Native f32 |
| 12 | BEST CASE | `crypto` | `Crc32Bench` | 2.570 | 2.692 | 2.475 | 3.722 | 2.57 | 0.95x | 1.04x | 0.69x | 0.68x | OK | Int Div/Mod & Bitwise |
| 13 | MEDIUM | `math` | `IntDivModBench` | 1.365 | 1.375 | 1.371 | 4.413 | 1.37 | 0.99x | 1.00x | 0.31x | 0.13x | OK | Int Div/Mod & Bitwise |
| 14 | MEDIUM | `filesys` | `FilesysBench` | 22.314 | 22.446 | 21.574 | - | 0.66 | 0.99x | 1.03x | - | 0.44x | OK | Memory, Bounds & LICM |
| 15 | MEDIUM | `math` | `SinCosBench` | 4.097 | 4.082 | 4.073 | - | 4.10 | 1.00x | 1.01x | - | 0.31x | OK | FP Intrinsics & Native f32 |
| 16 | MEDIUM | `image` | `RgbToGrayBench` | 0.106 | 0.105 | 0.108 | 2.448 | 0.11 | 1.01x | 0.98x | 0.04x | 0.05x | OK | NEON / Auto-Vectorization |
| 17 | MEDIUM | `concurrent` | `SpinLockBench` | 24.840 | 24.135 | 36.470 | - | 124.20 | 1.03x | 0.68x | - | 0.63x | OK | Atomics & Concurrency |
| 18 | MEDIUM | `filesys` | `MultiFileReadBench` | 26.822 | 26.028 | 24.151 | - | 3.20 | 1.03x | 1.11x | - | - | OK | Memory, Bounds & LICM |
| 19 | MEDIUM | `concurrent` | `CasContentionBench` | 11.420 | 10.938 | 10.227 | - | 11.42 | 1.04x | 1.12x | - | 0.99x | OK | Atomics & Concurrency |
| 20 | WORST CASE | `concurrent` | `FalseSharingBench` | 10.573 | 9.822 | 10.305 | - | 10.57 | 1.08x | 1.03x | - | 1.08x | OK | Atomics & Concurrency |
| 21 | WORST CASE | `alloc` | `ArenaBumpBench` | 1.710 | 1.573 | 1.724 | 4.632 | 1.71 | 1.09x | 0.99x | 0.37x | 0.75x | OK | Memory, Bounds & LICM |
| 22 | WORST CASE | `concurrent` | `AtomicBench` | 11.003 | 9.950 | 9.218 | 27.125 | 11.00 | 1.11x | 1.19x | 0.41x | 0.75x | OK | Atomics & Concurrency |
| 23 | WORST CASE | `concurrent` | `ThreadParallelBench` | 4.200 | 3.702 | 3.952 | - | 0.53 | 1.13x | 1.06x | - | 0.90x | OK | Atomics & Concurrency |
| 24 | WORST CASE | `concurrent` | `BarrierSyncBench` | 8.191 | 7.180 | 7.801 | - | 8.19 | 1.14x | 1.05x | - | 0.74x | OK | Atomics & Concurrency |
| 25 | WORST CASE | `lang` | `SwitchDenseBench` | 9.690 | 8.385 | 8.727 | 12.213 | 9.69 | 1.16x | 1.11x | 0.79x | 0.76x | OK | Calls, Inlining & RegAlloc |
| 26 | WORST CASE | `math` | `StatsBench` | 5.813 | 5.011 | 5.015 | - | 5.81 | 1.16x | 1.16x | - | 0.67x | OK | FP Intrinsics & Native f32 |
| 27 | WORST CASE | `buffer` | `StreamPipelineBench` | 30.503 | 25.672 | 25.075 | - | 1.82 | 1.19x | 1.22x | - | - | OK | Memory, Bounds & LICM |
| 28 | WORST CASE | `concurrent` | `MpscQueueBench` | 140.099 | 116.748 | 153.895 | - | 140.10 | 1.20x | 0.91x | - | 1.49x | OK | Atomics & Concurrency |
| 29 | WORST CASE | `math` | `ExpLogBench` | 5.183 | 4.172 | 4.161 | - | 5.18 | 1.24x | 1.25x | - | 0.40x | OK | FP Intrinsics & Native f32 |
| 30 | WORST CASE | `discrete` | `DiscreteSaxpyBench` | 0.271 | 0.218 | 0.283 | - | 0.27 | 1.24x | 0.96x | - | 0.25x | OK | Discrete & Parallel |
| 31 | NEEDS WORK | `sort` | `QuickSortBench` | 84.042 | 65.778 | 66.089 | 88.759 | 84.04 | 1.28x | 1.27x | 0.95x | 0.99x | OK | Memory, Bounds & LICM |
| 32 | NEEDS WORK | `crypto` | `SipHashBench` | 4.678 | 3.393 | 3.399 | - | 4.68 | 1.38x | 1.38x | - | 0.58x | OK | Int Div/Mod & Bitwise |
| 33 | NEEDS WORK | `math` | `RaySphereBench` | 1.855 | 1.287 | 1.743 | - | 1.86 | 1.44x | 1.06x | - | 0.67x | OK | FP Intrinsics & Native f32 |
| 34 | NEEDS WORK | `structures` | `HashMapBench` | 10.660 | 6.756 | 7.154 | 12.541 | 10.66 | 1.58x | 1.49x | 0.85x | 0.94x | OK | Memory, Bounds & LICM |
| 35 | NEEDS WORK | `structures` | `UnionFindBench` | 9.991 | 6.262 | 5.926 | - | 9.99 | 1.60x | 1.69x | - | 0.94x | OK | Memory, Bounds & LICM |
| 36 | NEEDS WORK | `crypto` | `XxHashBench` | 0.676 | 0.415 | 0.422 | - | 0.68 | 1.63x | 1.60x | - | 0.72x | OK | Int Div/Mod & Bitwise |
| 37 | NEEDS WORK | `math` | `MatrixBench` | 3.247 | 1.834 | 1.774 | - | 3.25 | 1.77x | 1.83x | - | 0.77x | OK | FP Intrinsics & Native f32 |
| 38 | NEEDS WORK | `parse` | `IntToStrBench` | 28.060 | 15.136 | 14.237 | - | 28.06 | 1.85x | 1.97x | - | 1.25x | OK | Memory, Bounds & LICM |
| 39 | NEEDS WORK | `parse` | `RleCompressBench` | 2.596 | 1.367 | 1.087 | - | 2.60 | 1.90x | 2.39x | - | 0.87x | OK | Memory, Bounds & LICM |
| 40 | NEEDS WORK | `string` | `StringScanBench` | 2.270 | 1.168 | 1.162 | 3.787 | 2.27 | 1.94x | 1.95x | 0.60x | 1.00x | OK | Memory, Bounds & LICM |
| 41 | NEEDS WORK | `crypto` | `HashBench` | 8.681 | 4.163 | 4.159 | 10.322 | 8.68 | 2.09x | 2.09x | 0.84x | 0.71x | OK | Int Div/Mod & Bitwise |
| 42 | NEEDS WORK | `math` | `FmaBench` | 0.798 | 0.378 | 0.527 | - | 0.80 | 2.11x | 1.51x | - | 0.74x | OK | FP Intrinsics & Native f32 |
| 43 | NEEDS WORK | `buffer` | `UnalignedReadBench` | 2.549 | 1.174 | 1.167 | - | 2.55 | 2.17x | 2.18x | - | 1.05x | OK | Memory, Bounds & LICM |
| 44 | NEEDS WORK | `math` | `AddBench` | 1.592 | 0.731 | 0.730 | 1.832 | 1.59 | 2.18x | 2.18x | 0.87x | 1.03x | OK | FP Intrinsics & Native f32 |
| 45 | NEEDS WORK | `sort` | `MergeSortBench` | 111.442 | 50.993 | 73.742 | - | 111.44 | 2.19x | 1.51x | - | 1.04x | OK | Memory, Bounds & LICM |
| 46 | NEEDS WORK | `math` | `SqrtBench` | 1.614 | 0.731 | 0.732 | 2.440 | 1.61 | 2.21x | 2.20x | 0.66x | 0.27x | OK | FP Intrinsics & Native f32 |
| 47 | NEEDS WORK | `lang` | `RecursionFibBench` | 1.535 | 0.692 | 0.707 | 1.117 | 1.49 | 2.22x | 2.17x | 1.37x | 0.48x | OK | Calls, Inlining & RegAlloc |
| 48 | NEEDS WORK | `filesys` | `RandomPreadBench` | 16.039 | 7.185 | 7.228 | - | 0.96 | 2.23x | 2.22x | - | - | OK | Memory, Bounds & LICM |
| 49 | NEEDS WORK | `audio` | `FftAudioBench` | 1.627 | 0.720 | 0.627 | - | 1.60 | 2.26x | 2.59x | - | 0.98x | OK | NEON / Auto-Vectorization |
| 50 | NEEDS WORK | `structures` | `BinarySearchBench` | 149.079 | 64.869 | 68.090 | - | 149.08 | 2.30x | 2.19x | - | 0.89x | OK | Memory, Bounds & LICM |
| 51 | NEEDS WORK | `parse` | `HexEncodeBench` | 2.467 | 1.044 | 1.065 | - | 2.47 | 2.36x | 2.32x | - | 0.67x | OK | Memory, Bounds & LICM |
| 52 | NEEDS WORK | `graph` | `DijkstraBench` | 34.292 | 14.366 | 13.094 | - | 34.29 | 2.39x | 2.62x | - | 0.92x | OK | Memory, Bounds & LICM |
| 53 | NEEDS WORK | `structures` | `BloomFilterBench` | 3.610 | 1.510 | 1.459 | - | 3.61 | 2.39x | 2.47x | - | 0.66x | OK | Memory, Bounds & LICM |
| 54 | NEEDS WORK | `crypto` | `Sha256Bench` | 7.317 | 3.054 | 3.315 | 14.536 | 7.32 | 2.40x | 2.21x | 0.50x | 0.55x | OK | Int Div/Mod & Bitwise |
| 55 | NEEDS WORK | `structures` | `MinHeapBench` | 68.788 | 28.652 | 29.309 | - | 68.79 | 2.40x | 2.35x | - | 0.89x | OK | Memory, Bounds & LICM |
| 56 | NEEDS WORK | `buffer` | `SoaVsAosBench` | 1.955 | 0.763 | 0.769 | - | 1.95 | 2.56x | 2.54x | - | 1.82x | OK | NEON / Auto-Vectorization |
| 57 | NEEDS WORK | `sort` | `SortBench` | 10.507 | 4.080 | 3.946 | 15.551 | 10.51 | 2.58x | 2.66x | 0.68x | 1.38x | OK | Memory, Bounds & LICM |
| 58 | NEEDS WORK | `parse` | `Base64Bench` | 2.090 | 0.806 | 0.786 | - | 2.09 | 2.59x | 2.66x | - | 0.77x | OK | Memory, Bounds & LICM |
| 59 | NEEDS WORK | `graph` | `BfsBench` | 3.381 | 1.287 | 1.411 | 3.130 | 3.38 | 2.63x | 2.40x | 1.08x | 0.97x | OK | Memory, Bounds & LICM |
| 60 | NEEDS WORK | `buffer` | `BufferBench` | 2.081 | 0.767 | 0.760 | - | 2.08 | 2.71x | 2.74x | - | 0.89x | OK | Memory, Bounds & LICM |
| 61 | NEEDS WORK | `structures` | `LruCacheBench` | 7.211 | 2.643 | 2.752 | - | 7.21 | 2.73x | 2.62x | - | 1.38x | OK | Memory, Bounds & LICM |
| 62 | NEEDS WORK | `math` | `ComplexFftBench` | 3.366 | 1.230 | 1.408 | - | 3.29 | 2.74x | 2.39x | - | 0.98x | OK | FP Intrinsics & Native f32 |
| 63 | NEEDS WORK | `structures` | `TrieLookupBench` | 13.891 | 4.587 | 5.163 | - | 13.89 | 3.03x | 2.69x | - | 0.75x | OK | Memory, Bounds & LICM |
| 64 | NEEDS WORK | `discrete` | `DiscreteMandelbrotBench` | 49.941 | 16.453 | 13.985 | - | 49.94 | 3.04x | 3.57x | - | 3.20x | OK | Discrete & Parallel |
| 65 | NEEDS WORK | `parse` | `JsonScanBench` | 2.713 | 0.815 | 0.950 | - | 2.71 | 3.33x | 2.86x | - | 2.00x | OK | Memory, Bounds & LICM |
| 66 | NEEDS WORK | `string` | `Utf8DecodeBench` | 1.310 | 0.384 | 0.385 | - | 1.31 | 3.41x | 3.40x | - | 1.17x | OK | Memory, Bounds & LICM |
| 67 | NEEDS WORK | `lang` | `BoundsCheckBench` | 0.159 | 0.046 | 0.093 | 3.309 | 0.16 | 3.46x | 1.71x | 0.05x | 0.86x | OK | Calls, Inlining & RegAlloc |
| 68 | NEEDS WORK | `cpu` | `BoundedSumBench` | 5.845 | 1.597 | 2.191 | 10.871 | 0.35 | 3.66x | 2.67x | 0.54x | 0.57x | OK | NEON / Auto-Vectorization |
| 69 | NEEDS WORK | `geo` | `PointInPolyBench` | 40.967 | 10.658 | 10.585 | - | 40.97 | 3.84x | 3.87x | - | 1.50x | OK | Memory, Bounds & LICM |
| 70 | NEEDS WORK | `image` | `BilinearScaleBench` | 4.284 | 1.095 | 1.018 | - | 4.28 | 3.91x | 4.21x | - | 1.20x | OK | NEON / Auto-Vectorization |
| 71 | NEEDS WORK | `geo` | `BvhIntersectBench` | 82.359 | 20.709 | 20.435 | - | 82.36 | 3.98x | 4.03x | - | 1.61x | OK | Memory, Bounds & LICM |
| 72 | NEEDS WORK | `lang` | `ClosureCallBench` | 3.946 | 0.964 | 0.954 | 4.387 | 3.95 | 4.09x | 4.14x | 0.90x | 1.26x | OK | Calls, Inlining & RegAlloc |
| 73 | NEEDS WORK | `math` | `BitOpsBench` | 2.752 | 0.662 | 0.928 | - | 2.75 | 4.16x | 2.97x | - | 0.74x | OK | Int Div/Mod & Bitwise |
| 74 | NEEDS WORK | `lang` | `ErrorPathBench` | 5.948 | 1.332 | 1.281 | - | 5.95 | 4.47x | 4.64x | - | 2.16x | OK | Calls, Inlining & RegAlloc |
| 75 | NEEDS WORK | `string` | `GrepScanBench` | 24.119 | 5.348 | 6.103 | - | 2.88 | 4.51x | 3.95x | - | - | OK | Memory, Bounds & LICM |
| 76 | NEEDS WORK | `lang` | `VirtualDispatchBench` | 4.385 | 0.968 | 0.954 | - | 4.38 | 4.53x | 4.60x | - | 0.91x | OK | Calls, Inlining & RegAlloc |
| 77 | NEEDS WORK | `image` | `ImageBlendBench` | 4.373 | 0.910 | 0.931 | - | 4.37 | 4.81x | 4.70x | - | 0.90x | OK | NEON / Auto-Vectorization |
| 78 | NEEDS WORK | `discrete` | `DiscreteNBodyBench` | 2.431 | 0.487 | 0.459 | - | 2.43 | 4.99x | 5.30x | - | 1.11x | OK | Discrete & Parallel |
| 79 | NEEDS WORK | `parse` | `RegexMatchBench` | 6.799 | 1.321 | 1.142 | - | 6.80 | 5.15x | 5.95x | - | 1.24x | OK | Memory, Bounds & LICM |
| 80 | NEEDS WORK | `discrete` | `DiscreteBlurBench` | 6.846 | 1.206 | 1.731 | - | 6.85 | 5.68x | 3.95x | - | 2.48x | OK | Discrete & Parallel |
| 81 | NEEDS WORK | `buffer` | `MemcpyStrideBench` | 9.802 | 1.720 | 1.817 | - | 9.80 | 5.70x | 5.39x | - | 0.79x | OK | Memory, Bounds & LICM |
| 82 | NEEDS WORK | `crypto` | `AesRoundBench` | 29.351 | 4.864 | 4.898 | - | 29.35 | 6.03x | 5.99x | - | 1.19x | OK | Int Div/Mod & Bitwise |
| 83 | NEEDS WORK | `parse` | `Lz77Bench` | 2.690 | 0.422 | 0.600 | - | 2.69 | 6.37x | 4.48x | - | 1.76x | OK | Memory, Bounds & LICM |
| 84 | NEEDS WORK | `parse` | `StrToIntBench` | 14.985 | 2.062 | 2.076 | - | 14.98 | 7.27x | 7.22x | - | 1.32x | OK | Memory, Bounds & LICM |
| 85 | NEEDS WORK | `image` | `BoxBlurBench` | 3.171 | 0.297 | 0.131 | 3.753 | 3.17 | 10.68x | 24.21x | 0.84x | 0.58x | OK | NEON / Auto-Vectorization |
| 86 | NEEDS WORK | `gpu` | `ShaderComputeBench` | 12.710 | 1.137 | 1.121 | - | 3.03 | 11.18x | 11.34x | - | 2.59x | OK | Discrete & Parallel |
| 87 | NEEDS WORK | `buffer` | `RingBufferBench` | 2.443 | 0.218 | 0.220 | 6.212 | 2.44 | 11.21x | 11.10x | 0.39x | 1.53x | OK | Memory, Bounds & LICM |
| 88 | NEEDS WORK | `image` | `SobelEdgeBench` | 5.484 | 0.448 | 0.428 | 4.814 | 5.48 | 12.24x | 12.81x | 1.14x | 0.63x | OK | NEON / Auto-Vectorization |
| 89 | NEEDS WORK | `discrete` | `DiscreteParticleBench` | 6.475 | 0.392 | 0.488 | - | 6.47 | 16.52x | 13.27x | - | 3.06x | OK | FP Intrinsics & Native f32 |
