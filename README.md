# vexlang/bench

An optimization arena for Vex (`vex/`), C23 (`c23/`), and Rust (`rust/`), bundled under `tests/run_bench.py`.

## Purpose

This suite exists to **measure and diagnose where to optimize** `vexc`, the native backends, and `vex.*` standard libraries -- not to boast about one language beating another. Workloads are standardized around predictable **per-million (`1M`)** units so every run produces repeatable `ms` and `ns/op` numbers on the same machine.

## Quick Commands

```bash
# Run all default Vex benchmarks (18 suites)
python3 bench/tests/run_bench.py

# Run the Vex vs C23 vs Rust optimization arena (16 matched suites, median of 3, checksum parity)
python3 bench/tests/run_bench.py --compare --runs 3

# Filter to one category or benchmark (e.g., math, alloc, sort, structures, string, crypto, image, io)
python3 bench/tests/run_bench.py --compare --filter sort

# Include localhost TCP loopback benchmark (requires loopback bind permission)
python3 bench/tests/run_bench.py --all
```

## Layout

Each language owns its own top-level folder with mirrored categories; `tests/` bundles all three together:

```text
bench/
  vex/        (.vex benchmarks across math, alloc, sort, structures, string, crypto, buffer, image, io, cpu, concurrent, filesys, time, networking, gpu)
  c23/        (matched C23 counterparts across 16 head-to-head suites)
  rust/       (matched Rust counterparts across 16 head-to-head suites)
  tests/
    run_bench.py
```

## Arena Suites

| Category | Benchmark | Scale / Work | Languages |
| --- | --- | --- | --- |
| `math` | `AddBench` | `1M` scalar `i64` + `f64` additions | Vex, C23, Rust |
| `math` | `StatsBench` | `1M` Welford mean/variance/min/max samples | Vex, C23, Rust |
| `math` | `MatrixBench` | `1M` 4x4 `mat4 * vec4` transforms (`f32`) | Vex, C23, Rust |
| `alloc` | `AllocBench` | `1M` heap object construct + mix + deconstruct | Vex, C23, Rust |
| `sort` | `SortBench` | `1M` `u32` 4-pass LSD 256-bucket radix sort | Vex, C23, Rust |
| `structures` | `HashMapBench` | `1M` open-addressing hash ops (`500k` put + `500k` get) | Vex, C23, Rust |
| `string` | `StringScanBench` | `1M` ASCII bytes word count + case fold + FNV-1a | Vex, C23, Rust |
| `crypto` | `HashBench` | `1M` ChaCha20 ARX quarter rounds (32-bit `rotl`) | Vex, C23, Rust |
| `buffer` | `BufferBench` | `1M` byte `#bounded` transform + rolling hash | Vex, C23, Rust |
| `image` | `ImageBlendBench` | `1M` RGBA8 pixel alpha-over blend + luma | Vex, C23, Rust |
| `io` | `ConsolePrintBench` | `1M` stdout print calls (`Console.print` / `fputs` / `print!`) | Vex, C23, Rust |
| `cpu` | `BoundedSumBench` | `16.7M` `#bounded` array loads + `2M` `vec4<f32>` adds | Vex, C23, Rust |
| `concurrent` | `ThreadParallelBench` | 4 OS threads x `2M` disjoint hash steps | Vex, C23, Rust |
| `concurrent` | `AtomicBench` | 4 OS threads x `250k` `atomic<u64>++` (`1M` exact) | Vex, C23, Rust |
| `filesys` | `FilesysBench` | 64 x 256 KiB write + stat + read (`32 MiB`) | Vex, C23, Rust |
| `time` | `TimeBench` | `1M` monotonic clock samples | Vex, C23, Rust |
| `networking` | `TlsCryptoBench` | 128 x 4 KiB pure-Vex TLS 1.3 ChaCha20Poly1305 + SHA-256 | Vex |
| `networking` | `TcpLoopbackBench` | 1024 x 4 KiB TCP loopback echo (`--all`) | Vex |
| `gpu` | `ShaderComputeBench` | 16 x 262k `#discrete` shader lanes (`4.19M`) | Vex |

## Scope and Limitations

- C23 compiles with `clang -O2 -std=c23 -pthread`; Rust compiles with `rustc -O` (pure `std`, zero crates); Vex compiles with `vexc build` (zero-clang native ARM64).
- Every head-to-head suite prints elapsed nanoseconds and a deterministic verification checksum as its final two lines; `--compare` fails if Vex, C23, and Rust disagree on the checksum.
- `TcpLoopbackBench` binds `127.0.0.1` and is gated under `--all` so restricted non-network sandboxes stay green by default.
