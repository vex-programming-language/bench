#!/usr/bin/env python3
"""Unified optimization arena runner bundling bench/vex, bench/c23, and bench/rust."""

from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
import json
import math
import platform
import shutil
import statistics
import subprocess
import sys
import tempfile
import time
from pathlib import Path


BENCH_ROOT = Path(__file__).resolve().parent.parent
WORKSPACE_ROOT = BENCH_ROOT.parent
VEXC = WORKSPACE_ROOT / "language" / "build" / "vexc"
VEXLANG_CLI = WORKSPACE_ROOT / "tools" / "vexlang"

SUITES: list[dict[str, object]] = [
    {
        "category": "math",
        "name": "AddBench",
        "path": "vex/math/AddBench.vex",
        "c23": "c23/math/add_bench.c",
        "rust": "rust/math/add_bench.rs",
        "ops": 1_000_000,
        "work": "1M i64 + f64 scalar additions",
        "group": "default",
    },
    {
        "category": "math",
        "name": "StatsBench",
        "path": "vex/math/StatsBench.vex",
        "c23": "c23/math/stats_bench.c",
        "rust": "rust/math/stats_bench.rs",
        "ops": 1_000_000,
        "work": "1M Welford mean/variance/min/max samples",
        "group": "default",
    },
    {
        "category": "math",
        "name": "MatrixBench",
        "path": "vex/math/MatrixBench.vex",
        "c23": "c23/math/matrix_bench.c",
        "rust": "rust/math/matrix_bench.rs",
        "ops": 1_000_000,
        "work": "1M 4x4 mat4*vec4 transforms (f32)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "SinCosBench",
        "path": "vex/math/SinCosBench.vex",
        "c23": "c23/math/sincos_bench.c",
        "rust": "rust/math/sincos_bench.rs",
        "ops": 1_000_000,
        "work": "1M sin(x) + cos(x) pairs (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "SqrtBench",
        "path": "vex/math/SqrtBench.vex",
        "c23": "c23/math/sqrt_bench.c",
        "rust": "rust/math/sqrt_bench.rs",
        "ops": 1_000_000,
        "work": "1M sqrt(x) calls (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "ExpLogBench",
        "path": "vex/math/ExpLogBench.vex",
        "c23": "c23/math/explog_bench.c",
        "rust": "rust/math/explog_bench.rs",
        "ops": 1_000_000,
        "work": "1M exp(x) + log(1+x) pairs (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "PowBench",
        "path": "vex/math/PowBench.vex",
        "c23": "c23/math/pow_bench.c",
        "rust": "rust/math/pow_bench.rs",
        "ops": 1_000_000,
        "work": "1M pow(base, exp) calls (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "Atan2Bench",
        "path": "vex/math/Atan2Bench.vex",
        "c23": "c23/math/atan2_bench.c",
        "rust": "rust/math/atan2_bench.rs",
        "ops": 1_000_000,
        "work": "1M atan2(y, x) calls (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "FmaBench",
        "path": "vex/math/FmaBench.vex",
        "c23": "c23/math/fma_bench.c",
        "rust": "rust/math/fma_bench.rs",
        "ops": 1_000_000,
        "work": "1M 4-lane multiply-add steps (f64)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "IntDivModBench",
        "path": "vex/math/IntDivModBench.vex",
        "c23": "c23/math/int_div_mod.c",
        "rust": "rust/math/int_div_mod.rs",
        "ops": 1_000_000,
        "work": "1M non-constant u64 div + mod pairs",
        "group": "default",
    },
    {
        "category": "math",
        "name": "BitOpsBench",
        "path": "vex/math/BitOpsBench.vex",
        "c23": "c23/math/bit_ops.c",
        "rust": "rust/math/bit_ops.rs",
        "ops": 1_000_000,
        "work": "1M 64-bit popcnt + bswap + clz + ctz ops",
        "group": "default",
    },
    {
        "category": "math",
        "name": "FixedPointBench",
        "path": "vex/math/FixedPointBench.vex",
        "c23": "c23/math/fixed_point.c",
        "rust": "rust/math/fixed_point.rs",
        "ops": 1_000_000,
        "work": "1M Q16.16 fixed-point MAC + clamp steps",
        "group": "default",
    },
    {
        "category": "math",
        "name": "ComplexFftBench",
        "path": "vex/math/ComplexFftBench.vex",
        "c23": "c23/math/complex_fft.c",
        "rust": "rust/math/complex_fft.rs",
        "ops": 1_024_000,
        "work": "200 x 1024-pt radix-2 FFT (1.024M butterflies)",
        "group": "default",
    },
    {
        "category": "math",
        "name": "RaySphereBench",
        "path": "vex/math/RaySphereBench.vex",
        "c23": "c23/math/ray_sphere.c",
        "rust": "rust/math/ray_sphere.rs",
        "ops": 1_000_000,
        "work": "1M analytic ray-sphere intersection tests (f64)",
        "group": "default",
    },
    {
        "category": "alloc",
        "name": "AllocBench",
        "path": "vex/alloc/AllocBench.vex",
        "c23": "c23/alloc/alloc_bench.c",
        "rust": "rust/alloc/alloc_bench.rs",
        "ops": 1_000_000,
        "work": "1M heap object construct+mix+deconstruct cycles",
        "group": "default",
    },
    {
        "category": "alloc",
        "name": "AllocEscapeBench",
        "path": "vex/alloc/AllocEscapeBench.vex",
        "c23": "c23/alloc/alloc_escape.c",
        "rust": "rust/alloc/alloc_escape.rs",
        "ops": 1_000_000,
        "work": "1M escaping heap objects (100 x 10k live batches)",
        "group": "default",
    },
    {
        "category": "alloc",
        "name": "ArenaBumpBench",
        "path": "vex/alloc/ArenaBumpBench.vex",
        "c23": "c23/alloc/arena_bump.c",
        "rust": "rust/alloc/arena_bump.rs",
        "ops": 1_000_000,
        "work": "1M bump-pointer slab allocations (100 x 10k)",
        "group": "default",
    },
    {
        "category": "sort",
        "name": "SortBench",
        "path": "vex/sort/SortBench.vex",
        "c23": "c23/sort/sort_bench.c",
        "rust": "rust/sort/sort_bench.rs",
        "ops": 1_000_000,
        "work": "1M u32 4-pass LSD 256-bucket radix sort",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "HashMapBench",
        "path": "vex/structures/HashMapBench.vex",
        "c23": "c23/structures/hashmap_bench.c",
        "rust": "rust/structures/hashmap_bench.rs",
        "ops": 1_000_000,
        "work": "1M open-addressing hash ops (500k put + 500k get)",
        "group": "default",
    },
    {
        "category": "string",
        "name": "StringScanBench",
        "path": "vex/string/StringScanBench.vex",
        "c23": "c23/string/string_scan.c",
        "rust": "rust/string/string_scan.rs",
        "ops": 1_000_000,
        "work": "1M ASCII bytes word count + fold + FNV-1a",
        "group": "default",
    },
    {
        "category": "string",
        "name": "Utf8DecodeBench",
        "path": "vex/string/Utf8DecodeBench.vex",
        "c23": "c23/string/utf8_decode.c",
        "rust": "rust/string/utf8_decode.rs",
        "ops": 1_000_000,
        "work": "1M UTF-8 bytes decoded to Unicode scalar values",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "HashBench",
        "path": "vex/crypto/HashBench.vex",
        "c23": "c23/crypto/hash_bench.c",
        "rust": "rust/crypto/hash_bench.rs",
        "ops": 1_000_000,
        "work": "1M ChaCha20 ARX quarter rounds (32-bit rotl)",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "BufferBench",
        "path": "vex/buffer/BufferBench.vex",
        "c23": "c23/buffer/buffer_bench.c",
        "rust": "rust/buffer/buffer_bench.rs",
        "ops": 1_000_000,
        "work": "1M byte #bounded transform + rolling hash",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "RingBufferBench",
        "path": "vex/buffer/RingBufferBench.vex",
        "c23": "c23/buffer/ring_buffer.c",
        "rust": "rust/buffer/ring_buffer.rs",
        "ops": 1_000_000,
        "work": "1M ring-buffer push + pop cycles (4096-slot)",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "MemcpyStrideBench",
        "path": "vex/buffer/MemcpyStrideBench.vex",
        "c23": "c23/buffer/memcpy_stride.c",
        "rust": "rust/buffer/memcpy_stride.rs",
        "ops": 1_000_000,
        "work": "1M strided u64 gather-scatter copies (16 MiB)",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "UnalignedReadBench",
        "path": "vex/buffer/UnalignedReadBench.vex",
        "c23": "c23/buffer/unaligned_read.c",
        "rust": "rust/buffer/unaligned_read.rs",
        "ops": 1_000_000,
        "work": "1M unaligned little-endian u64 byte-offset loads",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "SoaVsAosBench",
        "path": "vex/buffer/SoaVsAosBench.vex",
        "c23": "c23/buffer/soa_vs_aos.c",
        "rust": "rust/buffer/soa_vs_aos.rs",
        "ops": 1_000_000,
        "work": "1M 4-field f32 reductions (500k SoA + 500k AoS)",
        "group": "default",
    },
    {
        "category": "image",
        "name": "ImageBlendBench",
        "path": "vex/image/ImageBlendBench.vex",
        "c23": "c23/image/image_blend.c",
        "rust": "rust/image/image_blend.rs",
        "ops": 1_000_000,
        "work": "1M RGBA8 pixel alpha-over blend + luma",
        "group": "default",
    },
    {
        "category": "io",
        "name": "ConsolePrintBench",
        "path": "vex/io/ConsolePrintBench.vex",
        "c23": "c23/io/console_print.c",
        "rust": "rust/io/console_print.rs",
        "ops": 1_000_000,
        "work": "1M stdout print calls (Console.print/fputs/print!)",
        "group": "default",
    },
    {
        "category": "cpu",
        "name": "BoundedSumBench",
        "path": "vex/cpu/BoundedSumBench.vex",
        "c23": "c23/cpu/bounded_sum.c",
        "rust": "rust/cpu/bounded_sum.rs",
        "ops": 16_777_216,
        "work": "16.7M #bounded loads + 2M vec4<f32>",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "ThreadParallelBench",
        "path": "vex/concurrent/ThreadParallelBench.vex",
        "c23": "c23/concurrent/thread_parallel.c",
        "rust": "rust/concurrent/thread_parallel.rs",
        "ops": 8_000_000,
        "work": "4 OS threads x 2M disjoint hash steps",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "AtomicBench",
        "path": "vex/concurrent/AtomicBench.vex",
        "c23": "c23/concurrent/atomic_bench.c",
        "rust": "rust/concurrent/atomic_bench.rs",
        "ops": 1_000_000,
        "work": "4 OS threads x 250k atomic<u64>++ (1M total)",
        "group": "default",
    },
    {
        "category": "filesys",
        "name": "FilesysBench",
        "path": "vex/filesys/FilesysBench.vex",
        "c23": "c23/filesys/filesys_bench.c",
        "rust": "rust/filesys/filesys_bench.rs",
        "ops": 33_554_432,
        "work": "64 x 256 KiB write+stat+read (32 MiB)",
        "group": "default",
    },
    {
        "category": "time",
        "name": "TimeBench",
        "path": "vex/time/TimeBench.vex",
        "c23": "c23/time/time_bench.c",
        "rust": "rust/time/time_bench.rs",
        "ops": 1_000_000,
        "work": "1M monotonic clock samples",
        "group": "default",
    },
    {
        "category": "networking",
        "name": "TlsCryptoBench",
        "path": "vex/networking/TlsCryptoBench.vex",
        "ops": 524_288,
        "work": "128 x 4 KiB TLS 1.3 ChaCha20Poly1305 + SHA-256",
        "group": "default",
    },
    {
        "category": "networking",
        "name": "TcpLoopbackBench",
        "path": "vex/networking/TcpLoopbackBench.vex",
        "ops": 4_194_304,
        "work": "1024 x 4 KiB TCP loopback echo (requires localhost bind)",
        "group": "network",
    },
    {
        "category": "gpu",
        "name": "ShaderComputeBench",
        "path": "vex/gpu/ShaderComputeBench.vex",
        "c23": "c23/gpu/shader_compute.c",
        "rust": "rust/gpu/shader_compute.rs",
        "ops": 4_194_304,
        "work": "16 x 262k #discrete shader lanes (4.19M)",
        "group": "default",
    },
    {
        "category": "discrete",
        "name": "DiscreteSaxpyBench",
        "path": "vex/discrete/DiscreteSaxpyBench.vex",
        "c23": "c23/discrete/discrete_saxpy.c",
        "rust": "rust/discrete/discrete_saxpy.rs",
        "ops": 1_000_000,
        "work": "1M f32 SAXPY lanes (#discrete vs pthread vs thread::scope)",
        "group": "default",
    },
    {
        "category": "discrete",
        "name": "DiscreteMandelbrotBench",
        "path": "vex/discrete/DiscreteMandelbrotBench.vex",
        "c23": "c23/discrete/discrete_mandelbrot.c",
        "rust": "rust/discrete/discrete_mandelbrot.rs",
        "ops": 1_000_000,
        "work": "1M Mandelbrot pixels (1000x1000, max 64 iter, f32)",
        "group": "default",
    },
    {
        "category": "discrete",
        "name": "DiscreteBlurBench",
        "path": "vex/discrete/DiscreteBlurBench.vex",
        "c23": "c23/discrete/discrete_blur.c",
        "rust": "rust/discrete/discrete_blur.rs",
        "ops": 1_000_000,
        "work": "1M pixels 3x3 box blur stencil (1000x1000, f32)",
        "group": "default",
    },
    {
        "category": "discrete",
        "name": "DiscreteNBodyBench",
        "path": "vex/discrete/DiscreteNBodyBench.vex",
        "c23": "c23/discrete/discrete_nbody.c",
        "rust": "rust/discrete/discrete_nbody.rs",
        "ops": 1_000_000,
        "work": "1M pairwise N-body gravitational forces (1000x1000, f32)",
        "group": "default",
    },
    {
        "category": "discrete",
        "name": "DiscreteParticleBench",
        "path": "vex/discrete/DiscreteParticleBench.vex",
        "c23": "c23/discrete/discrete_particle.c",
        "rust": "rust/discrete/discrete_particle.rs",
        "ops": 1_000_000,
        "work": "1M particle Euler+bounce updates (250k x 4 steps, f32)",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "JsonScanBench",
        "path": "vex/parse/JsonScanBench.vex",
        "c23": "c23/parse/json_scan.c",
        "rust": "rust/parse/json_scan.rs",
        "ops": 1_000_000,
        "work": "1M JSON bytes structural tokenizer + int parse",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "CsvParseBench",
        "path": "vex/parse/CsvParseBench.vex",
        "c23": "c23/parse/csv_parse.c",
        "rust": "rust/parse/csv_parse.rs",
        "ops": 1_000_000,
        "work": "1M CSV bytes (50k 4-column numeric rows)",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "Base64Bench",
        "path": "vex/parse/Base64Bench.vex",
        "c23": "c23/parse/base64_bench.c",
        "rust": "rust/parse/base64_bench.rs",
        "ops": 999_999,
        "work": "1M bytes RFC 4648 Base64 encode + decode",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "HexEncodeBench",
        "path": "vex/parse/HexEncodeBench.vex",
        "c23": "c23/parse/hex_encode.c",
        "rust": "rust/parse/hex_encode.rs",
        "ops": 1_000_000,
        "work": "1M bytes lowercase hex encode + decode",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "RleCompressBench",
        "path": "vex/parse/RleCompressBench.vex",
        "c23": "c23/parse/rle_compress.c",
        "rust": "rust/parse/rle_compress.rs",
        "ops": 1_000_000,
        "work": "1M bytes run-length encode + decode",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "Lz77Bench",
        "path": "vex/parse/Lz77Bench.vex",
        "c23": "c23/parse/lz77_bench.c",
        "rust": "rust/parse/lz77_bench.rs",
        "ops": 1_000_000,
        "work": "1M bytes LZ77 3-byte hash-table match finder",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "IntToStrBench",
        "path": "vex/parse/IntToStrBench.vex",
        "c23": "c23/parse/int_to_str.c",
        "rust": "rust/parse/int_to_str.rs",
        "ops": 1_000_000,
        "work": "1M u64 -> decimal ASCII formatting",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "StrToIntBench",
        "path": "vex/parse/StrToIntBench.vex",
        "c23": "c23/parse/str_to_int.c",
        "rust": "rust/parse/str_to_int.rs",
        "ops": 1_000_000,
        "work": "1M 10-digit ASCII -> u64 decimal parses",
        "group": "default",
    },
    {
        "category": "parse",
        "name": "RegexMatchBench",
        "path": "vex/parse/RegexMatchBench.vex",
        "c23": "c23/parse/regex_match.c",
        "rust": "rust/parse/regex_match.rs",
        "ops": 1_000_000,
        "work": "1M bytes 3-state identifier/number DFA scan",
        "group": "default",
    },
    {
        "category": "sort",
        "name": "QuickSortBench",
        "path": "vex/sort/QuickSortBench.vex",
        "c23": "c23/sort/quick_sort.c",
        "rust": "rust/sort/quick_sort.rs",
        "ops": 1_000_000,
        "work": "1M u64 iterative Hoare quicksort",
        "group": "default",
    },
    {
        "category": "sort",
        "name": "MergeSortBench",
        "path": "vex/sort/MergeSortBench.vex",
        "c23": "c23/sort/merge_sort.c",
        "rust": "rust/sort/merge_sort.rs",
        "ops": 1_000_000,
        "work": "1M u64 bottom-up iterative merge sort",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "BinarySearchBench",
        "path": "vex/structures/BinarySearchBench.vex",
        "c23": "c23/structures/binary_search.c",
        "rust": "rust/structures/binary_search.rs",
        "ops": 1_000_000,
        "work": "1M lower-bound binary searches (262k array)",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "MinHeapBench",
        "path": "vex/structures/MinHeapBench.vex",
        "c23": "c23/structures/min_heap.c",
        "rust": "rust/structures/min_heap.rs",
        "ops": 1_000_000,
        "work": "1M binary min-heap ops (500k push + 500k pop)",
        "group": "default",
    },
    {
        "category": "graph",
        "name": "BfsBench",
        "path": "vex/graph/BfsBench.vex",
        "c23": "c23/graph/bfs_bench.c",
        "rust": "rust/graph/bfs_bench.rs",
        "ops": 1_000_000,
        "work": "BFS over 200k vertices / 1M directed edges",
        "group": "default",
    },
    {
        "category": "graph",
        "name": "DijkstraBench",
        "path": "vex/graph/DijkstraBench.vex",
        "c23": "c23/graph/dijkstra_bench.c",
        "rust": "rust/graph/dijkstra_bench.rs",
        "ops": 1_000_000,
        "work": "Dijkstra shortest paths (100k V / 1M weighted E)",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "UnionFindBench",
        "path": "vex/structures/UnionFindBench.vex",
        "c23": "c23/structures/union_find.c",
        "rust": "rust/structures/union_find.rs",
        "ops": 1_000_000,
        "work": "1M DSU ops (500k union + 500k find, 250k elems)",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "TrieLookupBench",
        "path": "vex/structures/TrieLookupBench.vex",
        "c23": "c23/structures/trie_lookup.c",
        "rust": "rust/structures/trie_lookup.rs",
        "ops": 1_000_000,
        "work": "1M 8-symbol prefix trie lookups (4096 keys)",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "BloomFilterBench",
        "path": "vex/structures/BloomFilterBench.vex",
        "c23": "c23/structures/bloom_filter.c",
        "rust": "rust/structures/bloom_filter.rs",
        "ops": 1_000_000,
        "work": "1M 3-hash Bloom filter ops (250k put + 750k get)",
        "group": "default",
    },
    {
        "category": "structures",
        "name": "LruCacheBench",
        "path": "vex/structures/LruCacheBench.vex",
        "c23": "c23/structures/lru_cache.c",
        "rust": "rust/structures/lru_cache.rs",
        "ops": 1_000_000,
        "work": "1M O(1) 4096-entry LRU cache get/put ops",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "Sha256Bench",
        "path": "vex/crypto/Sha256Bench.vex",
        "c23": "c23/crypto/sha256_bench.c",
        "rust": "rust/crypto/sha256_bench.rs",
        "ops": 1_000_000,
        "work": "1M bytes FIPS 180-4 SHA-256 (15,625 blocks)",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "Crc32Bench",
        "path": "vex/crypto/Crc32Bench.vex",
        "c23": "c23/crypto/crc32_bench.c",
        "rust": "rust/crypto/crc32_bench.rs",
        "ops": 1_000_000,
        "work": "1M bytes table-driven IEEE 802.3 CRC-32",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "XxHashBench",
        "path": "vex/crypto/XxHashBench.vex",
        "c23": "c23/crypto/xxhash_bench.c",
        "rust": "rust/crypto/xxhash_bench.rs",
        "ops": 1_000_000,
        "work": "1M u64 words 4-stripe XXH64 mixing",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "SipHashBench",
        "path": "vex/crypto/SipHashBench.vex",
        "c23": "c23/crypto/siphash_bench.c",
        "rust": "rust/crypto/siphash_bench.rs",
        "ops": 1_000_000,
        "work": "1M u64 words SipHash-2-4 ARX PRF",
        "group": "default",
    },
    {
        "category": "crypto",
        "name": "AesRoundBench",
        "path": "vex/crypto/AesRoundBench.vex",
        "c23": "c23/crypto/aes_round.c",
        "rust": "rust/crypto/aes_round.rs",
        "ops": 1_000_000,
        "work": "1M bytes AES-128 10-round block cipher",
        "group": "default",
    },
    {
        "category": "image",
        "name": "BoxBlurBench",
        "path": "vex/image/BoxBlurBench.vex",
        "c23": "c23/image/box_blur.c",
        "rust": "rust/image/box_blur.rs",
        "ops": 1_000_000,
        "work": "1M px 3x3 integer box blur (1000x1000)",
        "group": "default",
    },
    {
        "category": "image",
        "name": "SobelEdgeBench",
        "path": "vex/image/SobelEdgeBench.vex",
        "c23": "c23/image/sobel_edge.c",
        "rust": "rust/image/sobel_edge.rs",
        "ops": 1_000_000,
        "work": "1M px 3x3 Sobel edge detector (1000x1000)",
        "group": "default",
    },
    {
        "category": "image",
        "name": "RgbToGrayBench",
        "path": "vex/image/RgbToGrayBench.vex",
        "c23": "c23/image/rgb_to_gray.c",
        "rust": "rust/image/rgb_to_gray.rs",
        "ops": 1_000_000,
        "work": "1M RGB24 -> BT.601 grayscale pixels",
        "group": "default",
    },
    {
        "category": "image",
        "name": "BilinearScaleBench",
        "path": "vex/image/BilinearScaleBench.vex",
        "c23": "c23/image/bilinear_scale.c",
        "rust": "rust/image/bilinear_scale.rs",
        "ops": 1_000_000,
        "work": "1M px Q8 bilinear scale (512x512 -> 1000x1000)",
        "group": "default",
    },
    {
        "category": "audio",
        "name": "BiquadFilterBench",
        "path": "vex/audio/BiquadFilterBench.vex",
        "c23": "c23/audio/biquad_filter.c",
        "rust": "rust/audio/biquad_filter.rs",
        "ops": 1_000_000,
        "work": "1M f64 samples Direct Form II biquad IIR filter",
        "group": "default",
    },
    {
        "category": "audio",
        "name": "FftAudioBench",
        "path": "vex/audio/FftAudioBench.vex",
        "c23": "c23/audio/fft_audio.c",
        "rust": "rust/audio/fft_audio.rs",
        "ops": 1_013_760,
        "work": "220 x 512-pt Hann-windowed audio STFT",
        "group": "default",
    },
    {
        "category": "geo",
        "name": "PointInPolyBench",
        "path": "vex/geo/PointInPolyBench.vex",
        "c23": "c23/geo/point_in_poly.c",
        "rust": "rust/geo/point_in_poly.rs",
        "ops": 1_000_000,
        "work": "1M 2D point-in-polygon tests (16-vert star)",
        "group": "default",
    },
    {
        "category": "geo",
        "name": "BvhIntersectBench",
        "path": "vex/geo/BvhIntersectBench.vex",
        "c23": "c23/geo/bvh_intersect.c",
        "rust": "rust/geo/bvh_intersect.rs",
        "ops": 1_000_000,
        "work": "1M 3D ray-AABB traversals (63-node BVH)",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "CasContentionBench",
        "path": "vex/concurrent/CasContentionBench.vex",
        "c23": "c23/concurrent/cas_contention.c",
        "rust": "rust/concurrent/cas_contention.rs",
        "ops": 1_000_000,
        "work": "4 OS threads x 250k non-unit atomic fetch-add",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "SpinLockBench",
        "path": "vex/concurrent/SpinLockBench.vex",
        "c23": "c23/concurrent/spin_lock.c",
        "rust": "rust/concurrent/spin_lock.rs",
        "ops": 200_000,
        "work": "4 OS threads x 50k FIFO ticket spinlocks",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "SpscQueueBench",
        "path": "vex/concurrent/SpscQueueBench.vex",
        "c23": "c23/concurrent/spsc_queue.c",
        "rust": "rust/concurrent/spsc_queue.rs",
        "ops": 1_000_000,
        "work": "1M msgs lock-free 8-slot SPSC ring buffer",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "MpscQueueBench",
        "path": "vex/concurrent/MpscQueueBench.vex",
        "c23": "c23/concurrent/mpsc_queue.c",
        "rust": "rust/concurrent/mpsc_queue.rs",
        "ops": 1_000_000,
        "work": "1M msgs 4-producer MPSC atomic fan-in",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "FalseSharingBench",
        "path": "vex/concurrent/FalseSharingBench.vex",
        "c23": "c23/concurrent/false_sharing.c",
        "rust": "rust/concurrent/false_sharing.rs",
        "ops": 1_000_000,
        "work": "4 OS threads x 250k adjacent-line atomic++",
        "group": "default",
    },
    {
        "category": "concurrent",
        "name": "BarrierSyncBench",
        "path": "vex/concurrent/BarrierSyncBench.vex",
        "c23": "c23/concurrent/barrier_sync.c",
        "rust": "rust/concurrent/barrier_sync.rs",
        "ops": 1_000_000,
        "work": "4 OS threads x 25k sense-reversing barriers",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "VirtualDispatchBench",
        "path": "vex/lang/VirtualDispatchBench.vex",
        "c23": "c23/lang/virtual_dispatch.c",
        "rust": "rust/lang/virtual_dispatch.rs",
        "ops": 1_000_000,
        "work": "1M polymorphic vtable calls (4 subclasses)",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "ClosureCallBench",
        "path": "vex/lang/ClosureCallBench.vex",
        "c23": "c23/lang/closure_call.c",
        "rust": "rust/lang/closure_call.rs",
        "ops": 1_000_000,
        "work": "1M indirect function-reference calls",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "SwitchDenseBench",
        "path": "vex/lang/SwitchDenseBench.vex",
        "c23": "c23/lang/switch_dense.c",
        "rust": "rust/lang/switch_dense.rs",
        "ops": 1_000_000,
        "work": "1M dense 16-arm contiguous switch dispatches",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "SwitchSparseBench",
        "path": "vex/lang/SwitchSparseBench.vex",
        "c23": "c23/lang/switch_sparse.c",
        "rust": "rust/lang/switch_sparse.rs",
        "ops": 1_000_000,
        "work": "1M sparse 12-arm wide-key switch dispatches",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "RecursionFibBench",
        "path": "vex/lang/RecursionFibBench.vex",
        "c23": "c23/lang/recursion_fib.c",
        "rust": "rust/lang/recursion_fib.rs",
        "ops": 1_028_457,
        "work": "fib(28) naive recursion (1.03M call frames)",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "ErrorPathBench",
        "path": "vex/lang/ErrorPathBench.vex",
        "c23": "c23/lang/error_path.c",
        "rust": "rust/lang/error_path.rs",
        "ops": 1_000_000,
        "work": "1M checked calls (90% ok / 10% error sentinel)",
        "group": "default",
    },
    {
        "category": "lang",
        "name": "BoundsCheckBench",
        "path": "vex/lang/BoundsCheckBench.vex",
        "c23": "c23/lang/bounds_check.c",
        "rust": "rust/lang/bounds_check.rs",
        "ops": 1_000_000,
        "work": "1M u64 loads (500k checked + 500k #bounded)",
        "group": "default",
    },
    {
        "category": "filesys",
        "name": "MultiFileReadBench",
        "path": "vex/filesys/MultiFileReadBench.vex",
        "c23": "c23/filesys/multi_file_read.c",
        "rust": "rust/filesys/multi_file_read.rs",
        "ops": 8_388_608,
        "work": "8 MiB multi-dir walk + 512 file reads + FNV-1a",
        "group": "default",
    },
    {
        "category": "string",
        "name": "GrepScanBench",
        "path": "vex/string/GrepScanBench.vex",
        "c23": "c23/string/grep_scan.c",
        "rust": "rust/string/grep_scan.rs",
        "ops": 8_388_608,
        "work": "8 MiB line-oriented literal grep scan (4x2 MiB)",
        "group": "default",
    },
    {
        "category": "buffer",
        "name": "StreamPipelineBench",
        "path": "vex/buffer/StreamPipelineBench.vex",
        "c23": "c23/buffer/stream_pipeline.c",
        "rust": "rust/buffer/stream_pipeline.rs",
        "ops": 16_777_216,
        "work": "16 MiB chunked 64 KiB read -> transform -> write",
        "group": "default",
    },
    {
        "category": "filesys",
        "name": "RandomPreadBench",
        "path": "vex/filesys/RandomPreadBench.vex",
        "c23": "c23/filesys/random_pread.c",
        "rust": "rust/filesys/random_pread.rs",
        "ops": 16_777_216,
        "work": "4096 random 4 KiB pread blocks (16 MiB)",
        "group": "default",
    },
]


def java_source_path(entry: dict[str, object]) -> Path | None:
    if "java" in entry:
        p = BENCH_ROOT / str(entry["java"])
        return p if p.exists() else None
    p = BENCH_ROOT / "java" / str(entry["category"]) / f"{entry['name']}.java"
    return p if p.exists() else None


def build_binary(cmd: list[str], run_cmd: list[str]) -> dict[str, object]:
    t_build_0 = time.perf_counter()
    comp = subprocess.run(cmd, capture_output=True, text=True)
    build_ms = (time.perf_counter() - t_build_0) * 1000.0
    if comp.returncode != 0:
        return {
            "status": "BUILD_FAIL",
            "build_ms": round(build_ms, 2),
            "run_cmd": None,
            "error": (comp.stderr or comp.stdout).strip()[:400],
        }
    return {
        "status": "BUILT",
        "build_ms": round(build_ms, 2),
        "run_cmd": run_cmd,
    }


def pcore_wrap_cmd(run_cmd: list[str]) -> list[str]:
    if sys.platform == "darwin" and Path("/usr/sbin/taskpolicy").exists():
        return ["/usr/sbin/taskpolicy", "-a", "-t", "0", "-l", "0", *run_cmd]
    return run_cmd


def _run_once_timed(run_cmd: list[str]) -> tuple[int, float, int | None, str, str]:
    wrapped = pcore_wrap_cmd(run_cmd)
    t0 = time.perf_counter()
    res = subprocess.run(wrapped, capture_output=True, text=True, timeout=60)
    wall_ms = (time.perf_counter() - t0) * 1000.0
    if res.returncode != 0:
        return res.returncode, wall_ms, None, "", (res.stderr or res.stdout).strip()[:400]
    lines = [ln.strip() for ln in res.stdout.splitlines() if ln.strip()]
    kernel_ns: int | None = None
    checksum = ""
    if len(lines) >= 2 and lines[-2].isdigit():
        kernel_ns = int(lines[-2])
        checksum = lines[-1]
    elif len(lines) == 1 and lines[0].isdigit():
        kernel_ns = int(lines[0])
    return 0, wall_ms, kernel_ns, checksum, ""


def measure_binary(build_res: dict[str, object], runs: int, ops: int, warmup: int = 1) -> dict[str, object]:
    if build_res.get("status") != "BUILT":
        return {k: v for k, v in build_res.items() if k != "run_cmd"}

    run_cmd = build_res["run_cmd"]
    build_ms = build_res["build_ms"]
    for _ in range(max(0, warmup)):
        rc, w_ms, _, _, err = _run_once_timed(run_cmd)
        if rc != 0:
            return {
                "status": "RUN_FAIL",
                "build_ms": build_ms,
                "wall_ms": round(w_ms, 2),
                "error": err,
            }
    kernel_ns_samples: list[int] = []
    wall_samples: list[float] = []
    checksum = ""
    for _ in range(max(1, runs)):
        rc, wall_ms, k_ns, csum, err = _run_once_timed(run_cmd)
        if rc != 0:
            return {
                "status": "RUN_FAIL",
                "build_ms": build_ms,
                "wall_ms": round(wall_ms, 2),
                "error": err,
            }
        if k_ns is not None:
            kernel_ns_samples.append(k_ns)
        if csum:
            checksum = csum
        wall_samples.append(wall_ms)

    med_ns = statistics.median(kernel_ns_samples) if kernel_ns_samples else None
    return {
        "status": "PASS",
        "build_ms": build_ms,
        "kernel_ms": round(med_ns / 1_000_000.0, 3) if med_ns is not None else None,
        "ns_per_op": round(med_ns / ops, 2) if (med_ns is not None and ops > 0) else None,
        "wall_ms": round(statistics.median(wall_samples), 2),
        "checksum": checksum,
    }


def measure_compare_interleaved(
    lang_builds: dict[str, dict[str, object]],
    runs: int,
    ops: int,
    warmup: int = 1,
) -> dict[str, dict[str, object]]:
    results: dict[str, dict[str, object]] = {}
    active: list[str] = []
    samples_ns: dict[str, list[int]] = {}
    samples_wall: dict[str, list[float]] = {}
    checksums: dict[str, str] = {}

    for lang, bres in lang_builds.items():
        if bres.get("status") != "BUILT":
            results[lang] = {k: v for k, v in bres.items() if k != "run_cmd"}
        else:
            active.append(lang)
            samples_ns[lang] = []
            samples_wall[lang] = []
            checksums[lang] = ""

    for _ in range(max(0, warmup)):
        for lang in list(active):
            bres = lang_builds[lang]
            rc, w_ms, _, _, err = _run_once_timed(bres["run_cmd"])
            if rc != 0:
                results[lang] = {
                    "status": "RUN_FAIL",
                    "build_ms": bres["build_ms"],
                    "wall_ms": round(w_ms, 2),
                    "error": err,
                }
                active.remove(lang)

    for _ in range(max(1, runs)):
        for lang in list(active):
            bres = lang_builds[lang]
            rc, wall_ms, k_ns, csum, err = _run_once_timed(bres["run_cmd"])
            if rc != 0:
                results[lang] = {
                    "status": "RUN_FAIL",
                    "build_ms": bres["build_ms"],
                    "wall_ms": round(wall_ms, 2),
                    "error": err,
                }
                active.remove(lang)
                continue
            if k_ns is not None:
                samples_ns[lang].append(k_ns)
            if csum:
                checksums[lang] = csum
            samples_wall[lang].append(wall_ms)

    for lang in active:
        bres = lang_builds[lang]
        med_ns = statistics.median(samples_ns[lang]) if samples_ns[lang] else None
        results[lang] = {
            "status": "PASS",
            "build_ms": bres["build_ms"],
            "kernel_ms": round(med_ns / 1_000_000.0, 3) if med_ns is not None else None,
            "ns_per_op": round(med_ns / ops, 2) if (med_ns is not None and ops > 0) else None,
            "wall_ms": round(statistics.median(samples_wall[lang]), 2),
            "checksum": checksums[lang],
        }
    return results


def vex_build_cmd(entry: dict[str, object], build_dir: Path, debug: bool) -> tuple[list[str], list[str]]:
    src = BENCH_ROOT / str(entry["path"])
    out_bin = build_dir / f"{entry['category']}_{entry['name']}_vex"
    cmd = [sys.executable, str(VEXLANG_CLI), "build"]
    if debug:
        cmd.append("--debug")
    cmd.extend([str(src), "-o", str(out_bin)])
    return cmd, [str(out_bin)]


def c23_build_cmd(entry: dict[str, object], build_dir: Path, clang_bin: str) -> tuple[list[str], list[str]]:
    src = BENCH_ROOT / str(entry["c23"])
    out_bin = build_dir / f"{entry['category']}_{entry['name']}_c23"
    cmd = [clang_bin, "-O2", "-std=c23", "-pthread", str(src), "-lm", "-o", str(out_bin)]
    return cmd, [str(out_bin)]


def rust_build_cmd(entry: dict[str, object], build_dir: Path, rustc_bin: str) -> tuple[list[str], list[str]]:
    src = BENCH_ROOT / str(entry["rust"])
    out_bin = build_dir / f"{entry['category']}_{entry['name']}_rust"
    cmd = [rustc_bin, "-O", str(src), "-o", str(out_bin)]
    return cmd, [str(out_bin)]


def java_build_cmd(
    entry: dict[str, object], build_dir: Path, javac_bin: str, java_bin: str
) -> tuple[list[str], list[str]]:
    src = java_source_path(entry)
    cls_dir = build_dir / f"java_{entry['category']}_{entry['name']}"
    cls_dir.mkdir(parents=True, exist_ok=True)
    cmd = [javac_bin, "-d", str(cls_dir), str(src)]
    run_cmd = [java_bin, "-cp", str(cls_dir), str(entry["name"])]
    return cmd, run_cmd


def fmt_ratio(a: object, b: object) -> str:
    if not isinstance(a, float) or not isinstance(b, float) or b <= 0.0:
        return "-"
    return f"{a / b:.2f}x"


def geomean(values: list[float]) -> float | None:
    pos = [v for v in values if v > 0.0]
    if not pos:
        return None
    return math.exp(sum(math.log(v) for v in pos) / len(pos))


def parse_categories(raw: list[str] | None) -> set[str]:
    if not raw:
        return set()
    cats: set[str] = set()
    for item in raw:
        for part in item.split(","):
            p = part.strip().lower()
            if p:
                cats.add(p)
    return cats


def classify_tier(ratio: float | None, parity: bool) -> str:
    if not parity:
        return "FAIL"
    if ratio is None:
        return "-"
    if ratio < 0.99:
        return "BEST CASE"
    if ratio <= 1.05:
        return "MEDIUM"
    if ratio <= 1.25:
        return "WORST CASE"
    return "NEEDS WORK"


SUBSYSTEM_MAP: dict[str, tuple[str, str]] = {
    "BoxBlurBench": ("NEON / Auto-Vectorization", "Vectorize 3x3 integer pixel stencil loops with ARM64 NEON"),
    "RgbToGrayBench": ("NEON / Auto-Vectorization", "Vectorize RGB24->luma byte loads + widening mul-add"),
    "SobelEdgeBench": ("NEON / Auto-Vectorization", "Vectorize 3x3 gradient stencil + abs/clamp"),
    "ImageBlendBench": ("NEON / Auto-Vectorization", "Vectorize RGBA8 alpha-over blend lanes"),
    "BilinearScaleBench": ("NEON / Auto-Vectorization", "Hoist row pointers + vectorize Q8 bilinear interp"),
    "BoundedSumBench": ("NEON / Auto-Vectorization", "Auto-vectorize #bounded reduction loops with fadd/addv"),
    "SoaVsAosBench": ("NEON / Auto-Vectorization", "Vectorize contiguous SoA f32 reductions"),
    "SqrtBench": ("FP Intrinsics & Native f32", "Emit inline ARM64 fsqrt instead of libm call"),
    "FmaBench": ("FP Intrinsics & Native f32", "Fold a*b+c into ARM64 fmadd"),
    "SinCosBench": ("FP Intrinsics & Native f32", "Reduce call overhead / inline range reduction"),
    "ExpLogBench": ("FP Intrinsics & Native f32", "Reduce libm call framing overhead"),
    "PowBench": ("FP Intrinsics & Native f32", "Specialize small-exp pow / reduce call overhead"),
    "Atan2Bench": ("FP Intrinsics & Native f32", "Reduce libm call framing overhead"),
    "DiscreteParticleBench": ("FP Intrinsics & Native f32", "Emit native f32 s-register ops (fixes 1-ULP parity)"),
    "IntDivModBench": ("Int Div/Mod & Bitwise", "Strength-reduce div/mod + combine udiv/msub pairs"),
    "BitOpsBench": ("Int Div/Mod & Bitwise", "Emit native cnt/rev/clz/rbit instructions"),
    "HashBench": ("Int Div/Mod & Bitwise", "Native 32-bit w-reg ALU + fold (x<<k)|(x>>(32-k)) to ror"),
    "Sha256Bench": ("Int Div/Mod & Bitwise", "Native 32-bit w-reg ALU + ARM64 ror folding"),
    "AesRoundBench": ("Int Div/Mod & Bitwise", "Keep S-box/round state in regs + 32-bit w-reg ops"),
    "XxHashBench": ("Int Div/Mod & Bitwise", "Fold 64-bit rotate to ARM64 ror"),
    "SipHashBench": ("Int Div/Mod & Bitwise", "Fold 64-bit rotate to ARM64 ror"),
    "ArenaBumpBench": ("Memory, Bounds & LICM", "Hoist slice base/len + eliminate redundant bounds checks"),
    "RingBufferBench": ("Memory, Bounds & LICM", "Hoist ring buffer base/mask + keep head/tail in regs"),
    "MemcpyStrideBench": ("Memory, Bounds & LICM", "Strength-reduce strided address calc + hoist bounds"),
    "UnalignedReadBench": ("Memory, Bounds & LICM", "Coalesce 8-byte LE shift-or loads into single unaligned ldr"),
    "BufferBench": ("Memory, Bounds & LICM", "Hoist #bounded loop invariants + unroll"),
    "BloomFilterBench": ("Memory, Bounds & LICM", "Hoist bitset base/len + fold bit-mask indexing"),
    "Lz77Bench": ("Memory, Bounds & LICM", "Hoist window/hash table bases + reduce bounds checks"),
    "StrToIntBench": ("Memory, Bounds & LICM", "Hoist byte-slice base + eliminate inner bounds checks"),
    "RegexMatchBench": ("Memory, Bounds & LICM", "Emit jump table / keep DFA state in register"),
    "TrieLookupBench": ("Memory, Bounds & LICM", "Keep flat trie base in register + hoist bounds"),
    "BinarySearchBench": ("Memory, Bounds & LICM", "Use csel for branchless mid update + hoist base"),
    "MinHeapBench": ("Memory, Bounds & LICM", "Keep heap slice base in callee-saved reg"),
    "BvhIntersectBench": ("Memory, Bounds & LICM", "Keep AABB slab pointers in regs + inline fmin/fmax"),
    "PointInPolyBench": ("Memory, Bounds & LICM", "Hoist vertex arrays + reduce FP branch overhead"),
    "DiscreteNBodyBench": ("Discrete & Parallel", "Vectorize inner N-body loop + inline fsqrt"),
    "ShaderComputeBench": ("Discrete & Parallel", "Reduce per-lane call/store overhead in discrete kernels"),
    "DiscreteSaxpyBench": ("Discrete & Parallel", "Inline/vectorize SAXPY kernel inside chunk loop"),
    "VirtualDispatchBench": ("Calls, Inlining & RegAlloc", "Trim call prologue/epilogue + devirtualize/inline monomorphic"),
    "ClosureCallBench": ("Calls, Inlining & RegAlloc", "Trim indirect call frame setup"),
    "RecursionFibBench": ("Calls, Inlining & RegAlloc", "Shrink frame spill/reload footprint for small recursive fns"),
    "SwitchDenseBench": ("Calls, Inlining & RegAlloc", "Emit dense jump table (adr+ldrsw+add+br) instead of cmp chain"),
}


def subsystem_for(row: dict[str, object]) -> tuple[str, str]:
    name = str(row["name"])
    if name in SUBSYSTEM_MAP:
        return SUBSYSTEM_MAP[name]
    cat = str(row["category"])
    if cat in ("image", "audio"):
        return ("NEON / Auto-Vectorization", "Vectorize inner numeric loop")
    if cat in ("math", "geo"):
        return ("FP Intrinsics & Native f32", "Optimize scalar FP & register allocation")
    if cat in ("crypto",):
        return ("Int Div/Mod & Bitwise", "Native 32-bit w-reg ops & rotate folding")
    if cat in ("concurrent",):
        return ("Atomics & Concurrency", "Tune atomic spin/pause & cache-line padding")
    if cat in ("discrete", "gpu"):
        return ("Discrete & Parallel", "Chunk dispatch & kernel inlining")
    if cat in ("lang",):
        return ("Calls, Inlining & RegAlloc", "Call ABI, jump tables, and small-fn inlining")
    return ("Memory, Bounds & LICM", "Bounds-check hoisting, LICM, and register allocation")


def render_markdown_report(
    rows: list[dict[str, object]],
    host: dict[str, object],
    baseline_map: dict[str, float] | None = None,
) -> str:
    has_base = bool(baseline_map)
    has_java = any(isinstance(row.get("java"), dict) for row in rows)
    vc_ratios: list[float] = []
    vr_ratios: list[float] = []
    vj_ratios: list[float] = []
    base_ratios: list[float] = []
    passed = 0
    tier_counts = {"BEST CASE": 0, "MEDIUM": 0, "WORST CASE": 0, "NEEDS WORK": 0, "FAIL": 0}

    enriched: list[dict[str, object]] = []
    for row in rows:
        v = row["vex"]
        c = row["c23"]
        r = row["rust"]
        j = row.get("java")
        vk = v.get("kernel_ms") if isinstance(v, dict) else None
        ck = c.get("kernel_ms") if isinstance(c, dict) else None
        rk = r.get("kernel_ms") if isinstance(r, dict) else None
        jk = j.get("kernel_ms") if isinstance(j, dict) else None
        vns = v.get("ns_per_op") if isinstance(v, dict) else None
        parity = bool(row.get("parity"))
        vc = (vk / ck) if (isinstance(vk, (int, float)) and isinstance(ck, (int, float)) and ck > 0) else None
        vr = (vk / rk) if (isinstance(vk, (int, float)) and isinstance(rk, (int, float)) and rk > 0) else None
        vj = (vk / jk) if (isinstance(vk, (int, float)) and isinstance(jk, (int, float)) and jk > 0) else None
        tier = classify_tier(vc, parity)
        tier_counts[tier] = tier_counts.get(tier, 0) + 1
        if parity:
            passed += 1
            if vc is not None:
                vc_ratios.append(vc)
            if vr is not None:
                vr_ratios.append(vr)
            if vj is not None:
                vj_ratios.append(vj)
        base_ms = baseline_map.get(f"{row['category']}/{row['name']}") if baseline_map else None
        delta_ratio = (vk / base_ms) if (isinstance(vk, (int, float)) and isinstance(base_ms, (int, float)) and base_ms > 0) else None
        if delta_ratio is not None:
            base_ratios.append(delta_ratio)
        subsys, hint = subsystem_for(row)
        enriched.append({
            **row,
            "vk": vk,
            "ck": ck,
            "rk": rk,
            "jk": jk,
            "vns": vns,
            "vc": vc,
            "vr": vr,
            "vj": vj,
            "tier": tier,
            "subsys": subsys,
            "hint": hint,
            "base_ms": base_ms,
            "delta_ratio": delta_ratio,
        })

    gm_c = geomean(vc_ratios)
    gm_r = geomean(vr_ratios)
    gm_j = geomean(vj_ratios)
    gm_b = geomean(base_ratios)
    gm_c_s = f"{gm_c:.2f}x" if gm_c is not None else "-"
    gm_r_s = f"{gm_r:.2f}x" if gm_r is not None else "-"
    gm_j_s = f"{gm_j:.2f}x" if gm_j is not None else "-"
    gm_b_s = f"{gm_b:.2f}x" if gm_b is not None else "-"

    ts_unix = int(host.get("timestamp_unix") or time.time())
    dt_local = datetime.fromtimestamp(ts_unix).astimezone()
    dt_utc = datetime.fromtimestamp(ts_unix, tz=timezone.utc)
    ts_human = f"{dt_local.strftime('%Y-%m-%d %H:%M:%S %Z')} / {dt_utc.strftime('%Y-%m-%d %H:%M:%S UTC')}"

    lines: list[str] = []
    title_langs = "Vex vs C23 vs Rust vs Java" if has_java else "Vex vs C23 vs Rust"
    lines.append(f"# {title_langs} -- Compiler & Emitter Diagnostic Report")
    lines.append("")
    lines.append(f"- **As of**: `{ts_unix}` ({ts_human})")
    warmup_val = int(host.get("warmup", 0) or 0)
    warmup_note = f" (+{warmup_val} warmup)" if warmup_val > 0 else ""
    lines.append(
        f"- **Host**: `{host.get('arch', platform.machine())}` / `{host.get('os', platform.platform())}` "
        f"| **Mode**: `{host.get('mode', 'release')}` | **Runs**: median of `{host.get('runs', 3)}`{warmup_note}"
    )
    java_p_note = f", and OpenJDK ({len(vj_ratios)} matched)" if has_java else ""
    lines.append(f"- **Parity**: `{passed}/{len(rows)}` bit-for-bit exact across Vex, C23 (`clang -O2`), Rust (`rustc -O`){java_p_note}")
    java_gm_note = f" | **Vex/Java = `{gm_j_s}`**" if has_java else ""
    base_note = f" | **Geomean vs Baseline**: `{gm_b_s}`" if has_base else ""
    lines.append(f"- **Overall Geomean** (parity-passing): **Vex/C23 = `{gm_c_s}`** | **Vex/Rust = `{gm_r_s}`**{java_gm_note}{base_note}")
    if has_java:
        lines.append("")
        lines.append(
            "> **Why Java (OpenJDK) Is Included**: Comparing Vex with Java is **not** about competing on speed -- "
            "Java is included because Vex shares its authoring philosophy (strict nominal types, clean classes, "
            "memory/type safety, and higher-level abstractness) while compiling down to a boring, fast, predictable "
            "native binary targeting C/Rust speed (`<= 1.05x`)."
        )
    lines.append("")
    lines.append(
        "> **Backend Disclaimer (Vexembly / `vexm`)**: These numbers are compiled exclusively through the new "
        "**Vexembly (`vexm`)** IR and native ARM64 backend -- the legacy direct AST emitter has been completely "
        "removed. `vexm` is still actively being optimized after the zero-legacy cutover, so earlier pre-cutover "
        "snapshots (including `baseline.json`) reflect the retired legacy emitter while current numbers reflect "
        "the live `vexm` pipeline."
    )
    lines.append("")

    lines.append("## 1. Tier Scorecard")
    lines.append("")
    lines.append("| Tier | Definition (vs C23) | Suites | Share |")
    lines.append("| --- | --- | ---: | ---: |")
    n_tot = max(1, len(rows))
    tier_defs = [
        ("BEST CASE", "< 0.99x (beats clang -O2)"),
        ("MEDIUM", "0.99x -- 1.05x (ties clang -O2 within target margin)"),
        ("WORST CASE", "1.05x -- 1.25x (acceptable overhead ceiling)"),
        ("NEEDS WORK", "> 1.25x (optimization target)"),
        ("FAIL", "Parity mismatch or runtime failure"),
    ]
    for t_key, t_desc in tier_defs:
        cnt = tier_counts.get(t_key, 0)
        lines.append(f"| **{t_key}** | {t_desc} | {cnt} | {100.0 * cnt / n_tot:.1f}% |")
    lines.append("")

    def _band_counts(ratios: list[float]) -> tuple[int, int, int, int]:
        b_best = sum(1 for r in ratios if r < 0.99)
        b_med = sum(1 for r in ratios if 0.99 <= r <= 1.05)
        b_ok = sum(1 for r in ratios if 1.05 < r <= 1.25)
        b_over = sum(1 for r in ratios if r > 1.25)
        return b_best, b_med, b_ok, b_over

    c_b, c_m, c_o, c_x = _band_counts(vc_ratios)
    r_b, r_m, r_o, r_x = _band_counts(vr_ratios)
    lines.append("### Target Band Distribution")
    lines.append("")
    lines.append("| Band | vs C23 (`-O2`) | vs Rust (`-O`) |")
    lines.append("| --- | ---: | ---: |")
    lines.append(f"| **Best Case** (`< 0.99x`) | {c_b} ({100.0 * c_b / n_tot:.1f}%) | {r_b} ({100.0 * r_b / n_tot:.1f}%) |")
    lines.append(f"| **Medium** (`0.99x -- 1.05x`) | {c_m} ({100.0 * c_m / n_tot:.1f}%) | {r_m} ({100.0 * r_m / n_tot:.1f}%) |")
    lines.append(f"| **Worst Case** (`1.05x -- 1.25x`) | {c_o} ({100.0 * c_o / n_tot:.1f}%) | {r_o} ({100.0 * r_o / n_tot:.1f}%) |")
    lines.append(f"| **Needs Work** (`> 1.25x`) | {c_x} ({100.0 * c_x / n_tot:.1f}%) | {r_x} ({100.0 * r_x / n_tot:.1f}%) |")
    lines.append("")

    lines.append("## 2. Category Rollup (Fastest-to-Slowest vs C23)")
    lines.append("")
    lines.append("| Category | Suites | Parity | Geomean Vex/C23 | Geomean Vex/Rust | Best Suite | Worst Suite |")
    lines.append("| --- | ---: | ---: | ---: | ---: | --- | --- |")
    cats: dict[str, list[dict[str, object]]] = {}
    for item in enriched:
        cats.setdefault(str(item["category"]), []).append(item)
    cat_rows = []
    for cat, items in cats.items():
        c_ok = sum(1 for x in items if x["parity"])
        c_vc = geomean([float(x["vc"]) for x in items if x["parity"] and isinstance(x["vc"], float)])
        c_vr = geomean([float(x["vr"]) for x in items if x["parity"] and isinstance(x["vr"], float)])
        valid = [x for x in items if isinstance(x["vc"], float)]
        best_s = min(valid, key=lambda x: float(x["vc"])) if valid else None
        worst_s = max(valid, key=lambda x: float(x["vc"])) if valid else None
        cat_rows.append((c_vc if c_vc is not None else 999.0, cat, len(items), c_ok, c_vc, c_vr, best_s, worst_s))
    cat_rows.sort(key=lambda t: t[0])
    for _, cat, cnt, c_ok, c_vc, c_vr, best_s, worst_s in cat_rows:
        b_txt = f"`{best_s['name']}` ({best_s['vc']:.2f}x)" if best_s else "-"
        w_txt = f"`{worst_s['name']}` ({worst_s['vc']:.2f}x)" if worst_s else "-"
        vc_s = f"{c_vc:.2f}x" if c_vc is not None else "-"
        vr_s = f"{c_vr:.2f}x" if c_vr is not None else "-"
        lines.append(f"| `{cat}` | {cnt} | {c_ok}/{cnt} | {vc_s} | {vr_s} | {b_txt} | {w_txt} |")
    lines.append("")

    lines.append("## 3. Emitter & Compiler Action Queue (Suites > 1.25x vs C23 or FAIL)")
    lines.append("")
    lines.append("| Subsystem | Suites | Geomean Vex/C23 | Top Targets |")
    lines.append("| --- | ---: | ---: | --- |")
    sub_groups: dict[str, list[dict[str, object]]] = {}
    for item in enriched:
        if not item["parity"] or (isinstance(item["vc"], float) and float(item["vc"]) > 1.25):
            sub_groups.setdefault(str(item["subsys"]), []).append(item)
    sub_ranked = []
    for sub, items in sub_groups.items():
        s_gm = geomean([float(x["vc"]) for x in items if isinstance(x["vc"], float)])
        items_sorted = sorted(items, key=lambda x: (0 if not x["parity"] else 1, -(float(x["vc"]) if isinstance(x["vc"], float) else 0.0)))
        sub_ranked.append((s_gm if s_gm is not None else 999.0, len(items), sub, items_sorted))
    sub_ranked.sort(key=lambda t: (t[0], t[1]), reverse=True)
    for s_gm, cnt, sub, items_sorted in sub_ranked:
        parts: list[str] = []
        for x in items_sorted[:5]:
            tag = "FAIL" if not x["parity"] else f"{x['vc']:.2f}x"
            parts.append(f"`{x['name']}` ({tag})")
        top_str = ", ".join(parts)
        gm_s = f"{s_gm:.2f}x" if s_gm < 999.0 else "-"
        lines.append(f"| **{sub}** | {cnt} | {gm_s} | {top_str} |")
    lines.append("")

    wins = [x for x in enriched if x["tier"] in ("BEST CASE", "MEDIUM")]
    wins.sort(key=lambda x: float(x["vc"]) if isinstance(x["vc"], float) else 999.0)
    lines.append(f"## 4. Where Vex Matches or Beats C23 ({len(wins)} Suites <= 1.05x vs C23)")
    lines.append("")
    lines.append("| Category | Benchmark | Vex ms | C23 ms | Rust ms | Vex/C23 | Vex/Rust | Workload |")
    lines.append("| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |")
    for x in wins:
        lines.append(
            f"| `{x['category']}` | `{x['name']}` | {x['vk']:.3f} | {x['ck']:.3f} | {x['rk']:.3f} "
            f"| **{x['vc']:.2f}x** | {x['vr']:.2f}x | {x['work']} |"
        )
    lines.append("")

    lines.append(f"## 5. Master Table -- All {len(rows)} Benchmarks (Sorted Fastest-to-Slowest vs C23)")
    lines.append("")
    hdr = ["#", "Tier", "Category", "Benchmark", "Vex ms", "C23 ms", "Rust ms"]
    aln = ["---:", "---", "---", "---", "---:", "---:", "---:"]
    if has_java:
        hdr.append("Java ms")
        aln.append("---:")
    hdr.extend(["Vex ns/op", "Vex/C23", "Vex/Rust"])
    aln.extend(["---:", "---:", "---:"])
    if has_java:
        hdr.append("Vex/Java")
        aln.append("---:")
    if has_base:
        hdr.append("vs Base")
        aln.append("---:")
    hdr.extend(["Parity", "Subsystem"])
    aln.extend(["---", "---"])
    lines.append("| " + " | ".join(hdr) + " |")
    lines.append("| " + " | ".join(aln) + " |")

    master = sorted(
        enriched,
        key=lambda x: (0 if x["parity"] else 1, float(x["vc"]) if isinstance(x["vc"], float) else 999999.0),
    )
    for idx, x in enumerate(master, 1):
        vk_s = f"{x['vk']:.3f}" if isinstance(x["vk"], (int, float)) else str(x["vex"].get("status"))
        ck_s = f"{x['ck']:.3f}" if isinstance(x["ck"], (int, float)) else str(x["c23"].get("status"))
        rk_s = f"{x['rk']:.3f}" if isinstance(x["rk"], (int, float)) else str(x["rust"].get("status"))
        vns_s = f"{x['vns']:.2f}" if isinstance(x["vns"], (int, float)) else "-"
        vc_s = f"{x['vc']:.2f}x" if isinstance(x["vc"], float) else "-"
        vr_s = f"{x['vr']:.2f}x" if isinstance(x["vr"], float) else "-"
        p_s = "OK" if x["parity"] else "FAIL"
        cols = [str(idx), str(x["tier"]), f"`{x['category']}`", f"`{x['name']}`", vk_s, ck_s, rk_s]
        if has_java:
            jk_s = f"{x['jk']:.3f}" if isinstance(x["jk"], (int, float)) else (str(x["java"].get("status")) if isinstance(x.get("java"), dict) else "-")
            cols.append(jk_s)
        cols.extend([vns_s, vc_s, vr_s])
        if has_java:
            vj_s = f"{x['vj']:.2f}x" if isinstance(x["vj"], float) else "-"
            cols.append(vj_s)
        if has_base:
            d_s = f"{x['delta_ratio']:.2f}x" if isinstance(x["delta_ratio"], float) else "-"
            cols.append(d_s)
        cols.extend([p_s, str(x["subsys"])])
        lines.append("| " + " | ".join(cols) + " |")

    fails = [x for x in master if not x["parity"]]
    if fails:
        lines.append("")
        lines.append("## 6. Parity / Failure Details")
        lines.append("")
        for x in fails:
            j_chk = f" java=`{x['java'].get('checksum')}`" if isinstance(x.get("java"), dict) else ""
            lines.append(
                f"- **`{x['category']}/{x['name']}`**: "
                f"vex=`{x['vex'].get('checksum')}` c23=`{x['c23'].get('checksum')}` rust=`{x['rust'].get('checksum')}`{j_chk} "
                f"-- {x['hint']}"
            )
    lines.append("")
    return "\n".join(lines)


def load_baseline_map(path: Path) -> dict[str, float]:
    data = json.loads(path.read_text(encoding="utf-8"))
    out: dict[str, float] = {}
    for row in data.get("comparisons", []):
        v = row.get("vex", {})
        vk = v.get("kernel_ms")
        if isinstance(vk, (int, float)) and vk > 0:
            out[f"{row['category']}/{row['name']}"] = float(vk)
    return out


def main() -> int:
    parser = argparse.ArgumentParser(description="Optimization arena runner for vexlang/bench (vex, c23, rust).")
    parser.add_argument("--debug", action="store_true", help="Pass --debug to vexc build")
    parser.add_argument("--all", action="store_true", help="Include network-socket benches")
    parser.add_argument("--compare", action="store_true", help="Run head-to-head Vex vs C23 vs Rust (and Java) arena")
    parser.add_argument("--java-only", action="store_true", help="Only run suites that have a bench/java/ counterpart")
    parser.add_argument("--runs", type=int, default=3, help="Runs per benchmark (median reported, default 3)")
    parser.add_argument("--warmup", type=int, default=1, help="Discarded warmup runs per binary before timed runs (default 1)")
    parser.add_argument("--category", action="append", help="Filter by category (repeatable or comma-separated)")
    parser.add_argument("--filter", default="", help="Only run categories/names matching substring")
    parser.add_argument("--jobs", type=int, default=4, help="Parallel compilation workers (execution stays sequential)")
    parser.add_argument("--list-categories", action="store_true", help="List available categories and suite counts")
    parser.add_argument("--json", action="store_true", help="Emit machine-readable JSON")
    parser.add_argument("--save-json", default="", help="Write comparison JSON snapshot to file")
    parser.add_argument("--baseline", default="", help="Compare Vex times against a prior JSON snapshot")
    parser.add_argument("--report", default="", help="Generate unified Markdown diagnostic report to file")
    parser.add_argument("--from-json", default="", help="Generate --report from an existing JSON snapshot without running")
    args = parser.parse_args()

    if args.from_json:
        src_data = json.loads(Path(args.from_json).read_text(encoding="utf-8"))
        rows = src_data.get("comparisons", [])
        host = src_data.get("host", {})
        bmap = load_baseline_map(Path(args.baseline)) if args.baseline else None
        md = render_markdown_report(rows, host, bmap)
        if args.report:
            Path(args.report).write_text(md, encoding="utf-8")
            print(f"wrote report to {args.report} ({len(rows)} suites)")
        else:
            print(md)
        return 0 if all(row.get("parity") for row in rows) else 1

    if args.list_categories:
        counts: dict[str, list[int]] = {}
        for s in SUITES:
            cat = str(s["category"])
            if cat not in counts:
                counts[cat] = [0, 0, 0]
            counts[cat][0] += 1
            if "c23" in s and "rust" in s:
                counts[cat][1] += 1
            if java_source_path(s) is not None:
                counts[cat][2] += 1
        print(f"{'Category':<14} {'Total':>6} {'Vex/C23/Rust':>14} {'+Java':>8}")
        print("-" * 46)
        total_all = 0
        total_cmp = 0
        total_java = 0
        for cat, (t_cnt, c_cnt, j_cnt) in counts.items():
            total_all += t_cnt
            total_cmp += c_cnt
            total_java += j_cnt
            print(f"{cat:<14} {t_cnt:>6} {c_cnt:>14} {j_cnt:>8}")
        print("-" * 46)
        print(f"{'TOTAL':<14} {total_all:>6} {total_cmp:>14} {total_java:>8}")
        return 0

    if not VEXC.exists():
        print(f"error: vexc binary not found at {VEXC}", file=sys.stderr)
        return 2

    clang_bin = shutil.which("clang")
    rustc_bin = shutil.which("rustc") or ("/opt/homebrew/bin/rustc" if Path("/opt/homebrew/bin/rustc").exists() else None)
    javac_bin = ("/opt/homebrew/opt/openjdk/bin/javac" if Path("/opt/homebrew/opt/openjdk/bin/javac").exists() else shutil.which("javac"))
    java_bin = ("/opt/homebrew/opt/openjdk/bin/java" if Path("/opt/homebrew/opt/openjdk/bin/java").exists() else shutil.which("java"))
    cat_filter = parse_categories(args.category)

    selected = []
    for s in SUITES:
        if args.compare and ("c23" not in s or "rust" not in s):
            continue
        if args.java_only and java_source_path(s) is None:
            continue
        if not args.compare and not args.all and not args.filter and not cat_filter and not args.java_only and s["group"] != "default":
            continue
        if cat_filter and str(s["category"]).lower() not in cat_filter:
            continue
        if args.filter and args.filter.lower() not in f"{s['category']}/{s['name']}".lower():
            continue
        selected.append(s)

    if not selected:
        print("error: no benchmark suites matched the given filters", file=sys.stderr)
        return 2

    mode = "debug" if args.debug else "release"
    jobs = max(1, args.jobs)

    if args.compare:
        if not clang_bin or not rustc_bin:
            print(f"error: --compare requires clang ({clang_bin}) and rustc ({rustc_bin})", file=sys.stderr)
            return 2

        rows: list[dict[str, object]] = []
        with tempfile.TemporaryDirectory(prefix="vex_bench_cmp_") as tmp:
            build_dir = Path(tmp)
            build_tasks: dict[tuple[int, str], tuple[list[str], list[str]]] = {}
            for idx, entry in enumerate(selected):
                build_tasks[(idx, "vex")] = vex_build_cmd(entry, build_dir, args.debug)
                build_tasks[(idx, "c23")] = c23_build_cmd(entry, build_dir, clang_bin)
                build_tasks[(idx, "rust")] = rust_build_cmd(entry, build_dir, rustc_bin)
                if javac_bin and java_bin and java_source_path(entry) is not None:
                    build_tasks[(idx, "java")] = java_build_cmd(entry, build_dir, javac_bin, java_bin)

            built: dict[tuple[int, str], dict[str, object]] = {}
            for idx, entry in enumerate(selected):
                cmd, run_cmd = build_tasks[(idx, "vex")]
                built[(idx, "vex")] = build_binary(cmd, run_cmd)
            with ThreadPoolExecutor(max_workers=jobs) as pool:
                fut_map = {
                    pool.submit(build_binary, cmd, run_cmd): key
                    for key, (cmd, run_cmd) in build_tasks.items()
                    if key[1] != "vex"
                }
                for fut, key in fut_map.items():
                    built[key] = fut.result()

            time.sleep(0.5)
            for idx, entry in enumerate(selected):
                ops = int(entry["ops"])
                lang_builds: dict[str, dict[str, object]] = {
                    "vex": built[(idx, "vex")],
                    "c23": built[(idx, "c23")],
                    "rust": built[(idx, "rust")],
                }
                if (idx, "java") in built:
                    lang_builds["java"] = built[(idx, "java")]
                measured = measure_compare_interleaved(lang_builds, args.runs, ops, args.warmup)
                v = {**entry, **measured["vex"]}
                c = measured["c23"]
                r = measured["rust"]
                j = measured.get("java")
                parity = (
                    v.get("status") == "PASS"
                    and c.get("status") == "PASS"
                    and r.get("status") == "PASS"
                    and v.get("checksum") == c.get("checksum") == r.get("checksum")
                    and (j is None or (j.get("status") == "PASS" and j.get("checksum") == v.get("checksum")))
                )
                row_dict: dict[str, object] = {
                    "category": entry["category"],
                    "name": entry["name"],
                    "ops": entry["ops"],
                    "work": entry["work"],
                    "vex": v,
                    "c23": c,
                    "rust": r,
                    "parity": parity,
                }
                if j is not None:
                    row_dict["java"] = j
                rows.append(row_dict)

        host_info = {"timestamp_unix": int(time.time()), "os": platform.platform(), "arch": platform.machine(), "mode": mode, "runs": args.runs, "warmup": args.warmup}
        payload = {"host": host_info, "comparisons": rows}
        if args.save_json:
            Path(args.save_json).write_text(json.dumps(payload, indent=2), encoding="utf-8")
        if args.report:
            bmap = load_baseline_map(Path(args.baseline)) if args.baseline else None
            md = render_markdown_report(rows, host_info, bmap)
            Path(args.report).write_text(md, encoding="utf-8")

        if args.json:
            print(json.dumps(payload, indent=2))
        else:
            has_java = any(isinstance(row.get("java"), dict) for row in rows)
            title_langs = "Vex vs C23 vs Rust vs Java" if has_java else "Vex vs C23 vs Rust"
            print(
                f"vexlang/bench optimization arena: {title_langs} "
                f"({platform.machine()}, {platform.system()}, {mode}, median of {args.runs}, {len(rows)} suites)"
            )
            if has_java:
                print(
                    f"{'Category':<11} {'Benchmark':<22} {'Vex ms':>8} {'C23 ms':>8} {'Rust ms':>8} {'Java ms':>8} "
                    f"{'Vex/C23':>8} {'Vex/Rust':>9} {'Vex/Java':>9} {'Parity':>7}"
                )
                print("-" * 108)
            else:
                print(
                    f"{'Category':<11} {'Benchmark':<24} {'Vex ms':>9} {'C23 ms':>9} {'Rust ms':>9} "
                    f"{'Vex ns/op':>10} {'Vex/C23':>8} {'Vex/Rust':>9} {'Parity':>7}"
                )
                print("-" * 106)
            vc_ratios: list[float] = []
            vr_ratios: list[float] = []
            vj_ratios: list[float] = []
            passed = 0
            for row in rows:
                v = row["vex"]
                c = row["c23"]
                r = row["rust"]
                j = row.get("java")
                vk_val = v.get("kernel_ms")
                ck_val = c.get("kernel_ms")
                rk_val = r.get("kernel_ms")
                jk_val = j.get("kernel_ms") if isinstance(j, dict) else None
                vk = f"{vk_val:.3f}" if isinstance(vk_val, float) else str(v.get("status"))
                ck = f"{ck_val:.3f}" if isinstance(ck_val, float) else str(c.get("status"))
                rk = f"{rk_val:.3f}" if isinstance(rk_val, float) else str(r.get("status"))
                jk = f"{jk_val:.3f}" if isinstance(jk_val, float) else (str(j.get("status")) if isinstance(j, dict) else "-")
                vns = f"{v['ns_per_op']:.2f}" if isinstance(v.get("ns_per_op"), float) else "-"
                if row["parity"]:
                    passed += 1
                    if isinstance(vk_val, float) and isinstance(ck_val, float) and ck_val > 0.0:
                        vc_ratios.append(vk_val / ck_val)
                    if isinstance(vk_val, float) and isinstance(rk_val, float) and rk_val > 0.0:
                        vr_ratios.append(vk_val / rk_val)
                    if isinstance(vk_val, float) and isinstance(jk_val, float) and jk_val > 0.0:
                        vj_ratios.append(vk_val / jk_val)
                pstr = "OK" if row["parity"] else "FAIL"
                if has_java:
                    print(
                        f"{row['category']:<11} {row['name']:<22} {vk:>8} {ck:>8} {rk:>8} {jk:>8} "
                        f"{fmt_ratio(vk_val, ck_val):>8} {fmt_ratio(vk_val, rk_val):>9} "
                        f"{fmt_ratio(vk_val, jk_val):>9} {pstr:>7}"
                    )
                else:
                    print(
                        f"{row['category']:<11} {row['name']:<24} {vk:>9} {ck:>9} {rk:>9} "
                        f"{vns:>10} {fmt_ratio(vk_val, ck_val):>8} "
                        f"{fmt_ratio(vk_val, rk_val):>9} {pstr:>7}"
                    )
                if not row["parity"]:
                    j_chk = f" java={j.get('checksum')}" if isinstance(j, dict) else ""
                    print(f"  checksums: vex={v.get('checksum')} c23={c.get('checksum')} rust={r.get('checksum')}{j_chk}")
                    for lbl, res in (("vex", v), ("c23", c), ("rust", r), ("java", j)):
                        if isinstance(res, dict) and res.get("status") != "PASS" and res.get("error"):
                            print(f"  {lbl} error: {res['error']}")
            print("-" * (108 if has_java else 106))
            gm_c = geomean(vc_ratios)
            gm_r = geomean(vr_ratios)
            gm_j = geomean(vj_ratios)
            gm_c_str = f"{gm_c:.2f}x" if gm_c is not None else "-"
            gm_r_str = f"{gm_r:.2f}x" if gm_r is not None else "-"
            gm_j_str = f", Vex/Java={gm_j:.2f}x" if gm_j is not None else ""
            print(
                f"Summary: {passed}/{len(rows)} parity OK | "
                f"geomean Vex/C23={gm_c_str}, Vex/Rust={gm_r_str}{gm_j_str} (parity-passing suites)"
            )
            if args.report:
                print(f"Report written: {args.report}")
            if args.save_json:
                print(f"Snapshot saved: {args.save_json}")
        return 0 if all(row["parity"] for row in rows) else 1

    results: list[dict[str, object]] = []
    with tempfile.TemporaryDirectory(prefix="vex_bench_") as tmp:
        build_dir = Path(tmp)
        build_tasks_v = [vex_build_cmd(entry, build_dir, args.debug) for entry in selected]
        built_v: list[dict[str, object]] = [{}] * len(selected)
        for idx, (cmd, out_bin) in enumerate(build_tasks_v):
            built_v[idx] = build_binary(cmd, out_bin)
        for idx, entry in enumerate(selected):
            results.append({**entry, **measure_binary(built_v[idx], args.runs, int(entry["ops"]))})

    if args.json:
        payload = {
            "host": {
                "os": platform.platform(),
                "arch": platform.machine(),
                "mode": mode,
            },
            "results": results,
        }
        print(json.dumps(payload, indent=2))
    else:
        print(f"vexlang/bench ({platform.machine()}, {platform.system()}, {mode}, {len(results)} suites)")
        print(f"{'Category':<12} {'Benchmark':<24} {'Status':<8} {'Build ms':>9} {'Kernel ms':>10} {'ns/op':>8}  Work")
        print("-" * 112)
        for r in results:
            k_str = f"{r['kernel_ms']:.3f}" if isinstance(r.get("kernel_ms"), float) else "-"
            n_str = f"{r['ns_per_op']:.2f}" if isinstance(r.get("ns_per_op"), float) else "-"
            print(
                f"{r['category']:<12} {r['name']:<24} {r['status']:<8} "
                f"{r['build_ms']:>9.2f} {k_str:>10} {n_str:>8}  {r['work']}"
            )
            if r["status"] != "PASS" and r.get("error"):
                print(f"  error: {r['error']}")

    return 0 if all(r["status"] == "PASS" for r in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
