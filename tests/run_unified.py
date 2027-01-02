#!/usr/bin/env python3
"""
Unified single-runner arena harness for vexlang/bench.

Generates and compiles ONE single executable / main class per language
(Vex, C23, Rust, Java) that invokes all 89 matched benchmarks as function calls,
collects (elapsed_ns, checksum) in memory, and prints all 89 results at once
after a single marker line.

Does not modify bench/baseline.json or any standalone benchmark source file.
"""

from __future__ import annotations

import argparse
import json
import math
import platform
import re
import shutil
import statistics
import subprocess
import sys
import time
from pathlib import Path

TESTS_DIR = Path(__file__).resolve().parent
BENCH_ROOT = TESTS_DIR.parent
WORKSPACE_ROOT = BENCH_ROOT.parent
UNIFIED_DIR = BENCH_ROOT / "build" / "unified"
VEXC = WORKSPACE_ROOT / "language" / "build" / "vexc"

sys.path.insert(0, str(TESTS_DIR))
import run_bench as rb  # noqa: E402

MARKER = "=== UNIFIED_RESULTS ==="


def matched_suites() -> list[dict[str, object]]:
    return [s for s in rb.SUITES if "c23" in s and "rust" in s and rb.java_source_path(s) is not None]


def is_signed_c23(c_src: str) -> bool:
    return bool(re.search(r'printf\("%llu\\n%lld\\n"', c_src))


def to_snake(name: str) -> str:
    s1 = re.sub(r"(.)([A-Z][a-z]+)", r"\1_\2", name)
    return re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", s1).lower()


# ---------------------------------------------------------------------------
# 1. C23 unified single binary
# ---------------------------------------------------------------------------

def generate_c23_unified(suites: list[dict[str, object]], out_dir: Path) -> list[Path]:
    out_dir.mkdir(parents=True, exist_ok=True)
    header = out_dir / "bench_unified.h"
    header.write_text(
        "#ifndef BENCH_UNIFIED_H\n"
        "#define BENCH_UNIFIED_H\n"
        "#include <stdint.h>\n"
        "typedef struct {\n"
        "    uint64_t elapsed_ns;\n"
        "    uint64_t checksum_u64;\n"
        "    int64_t checksum_i64;\n"
        "    int is_signed;\n"
        "    int status;\n"
        "} BenchResult;\n"
        "#endif\n",
        encoding="utf-8",
    )

    c_files: list[Path] = []
    decls: list[str] = []
    calls: list[str] = []

    for idx, s in enumerate(suites):
        name = str(s["name"])
        cat = str(s["category"])
        fn = f"bench_{cat}_{name}"
        src_text = (BENCH_ROOT / str(s["c23"])).read_text(encoding="utf-8")

        signed = is_signed_c23(src_text)
        body = '#include "bench_unified.h"\n' + src_text

        # Replace int main(void) with BenchResult bench_<cat>_<Name>(void)
        m_main = re.search(r"\bint\s+main\s*\(\s*void\s*\)", body)
        if not m_main:
            raise RuntimeError(f"C23 {name}: could not find 'int main(void)'")

        prefix = body[:m_main.start()]
        rest = body[m_main.end():]

        # Track the last printf inside main
        if name == "ConsolePrintBench":
            rest = re.sub(
                r'printf\("\\n%llu\\n1000000\\n",\s*\(unsigned long long\)\s*elapsed_ns\);',
                "_u_res.elapsed_ns = (uint64_t)(elapsed_ns); _u_res.checksum_u64 = 1000000ULL; _u_res.is_signed = 0;",
                rest,
                count=1,
            )
        else:
            m_pr = re.search(
                r'printf\("%llu\\n%(llu|lld)\\n",\s*\(unsigned long long\)\s*([^,]+),\s*\((?:unsigned long long|long long)\)\s*([^)]+)\);',
                rest,
            )
            if not m_pr:
                # Fallback for printf without cast on second arg
                m_pr = re.search(
                    r'printf\("%llu\\n%(llu|lld)\\n",\s*([^,]+),\s*([^;]+)\);',
                    rest,
                )
            if not m_pr:
                raise RuntimeError(f"C23 {name}: could not match final printf")
            fmt_kind = m_pr.group(1)
            arg_ns = m_pr.group(2).strip()
            arg_chk = m_pr.group(3).strip()
            if fmt_kind == "lld":
                repl = (
                    f"_u_res.elapsed_ns = (uint64_t)({arg_ns}); "
                    f"_u_res.checksum_i64 = (int64_t)({arg_chk}); "
                    f"_u_res.is_signed = 1;"
                )
            else:
                repl = (
                    f"_u_res.elapsed_ns = (uint64_t)({arg_ns}); "
                    f"_u_res.checksum_u64 = (uint64_t)({arg_chk}); "
                    f"_u_res.is_signed = 0;"
                )
            rest = rest[:m_pr.start()] + repl + rest[m_pr.end():]

        # Insert BenchResult _u_res = {0}; right after opening '{' of main
        brace_pos = rest.find("{")
        rest = rest[:brace_pos + 1] + "\n    BenchResult _u_res = {0, 0, 0, " + ("1" if signed else "0") + ", 0};\n" + rest[brace_pos + 1:]

        # Rewrite all `return <expr>;` inside main body
        rest = re.sub(
            r"\breturn\s+([^;]+);",
            r"{ _u_res.status = (int)(\1); return _u_res; }",
            rest,
        )

        unit_path = out_dir / f"b_{cat}_{name}.c"
        unit_path.write_text(f"{prefix}BenchResult {fn}(void){rest}", encoding="utf-8")
        c_files.append(unit_path)
        decls.append(f"extern BenchResult {fn}(void);")
        calls.append(f'    results[{idx}] = {fn}(); names[{idx}] = "{cat}/{name}";')

    n = len(suites)
    main_c = out_dir / "main.c"
    main_c.write_text(
        "#include <stdio.h>\n"
        '#include "bench_unified.h"\n\n'
        + "\n".join(decls)
        + "\n\nint main(void)\n{\n"
        + f"    BenchResult results[{n}];\n"
        + f"    const char *names[{n}];\n"
        + "\n".join(calls)
        + f'\n    printf("\\n{MARKER}\\n");\n'
        + f"    for (int i = 0; i < {n}; i++) {{\n"
        + "        if (results[i].is_signed) {\n"
        + '            printf("%s %llu %lld\\n", names[i], (unsigned long long)results[i].elapsed_ns, (long long)results[i].checksum_i64);\n'
        + "        } else {\n"
        + '            printf("%s %llu %llu\\n", names[i], (unsigned long long)results[i].elapsed_ns, (unsigned long long)results[i].checksum_u64);\n'
        + "        }\n"
        + "    }\n"
        + "    fflush(stdout);\n"
        + "    return 0;\n"
        + "}\n",
        encoding="utf-8",
    )
    return [main_c, *c_files]


# ---------------------------------------------------------------------------
# 2. Rust unified single binary
# ---------------------------------------------------------------------------

def generate_rust_unified(suites: list[dict[str, object]], out_dir: Path) -> Path:
    out_dir.mkdir(parents=True, exist_ok=True)
    mods: list[str] = []
    calls: list[str] = []

    for s in suites:
        name = str(s["name"])
        cat = str(s["category"])
        mod_name = f"b_{cat}_{to_snake(name)}"
        src_text = (BENCH_ROOT / str(s["rust"])).read_text(encoding="utf-8")

        m_main = re.search(r"\bfn\s+main\s*\(\s*\)", src_text)
        if not m_main:
            raise RuntimeError(f"Rust {name}: could not find 'fn main()'")

        prefix = src_text[:m_main.start()]
        rest = src_text[m_main.end():]

        if name == "ConsolePrintBench":
            rest = re.sub(
                r'println!\("\\n\{\}\\n1000000",\s*elapsed_ns\);',
                'return (elapsed_ns, "1000000".to_string());',
                rest,
                count=1,
            )
        else:
            # Find the last two println! calls (allow nested parens in arg)
            matches = list(re.finditer(r'println!\("([^"]*)",\s*(.+?)\);', rest))
            if len(matches) < 2:
                raise RuntimeError(f"Rust {name}: expected >=2 println! calls, found {len(matches)}")
            m_ns = matches[-2]
            m_chk = matches[-1]
            expr_ns = m_ns.group(2).strip()
            expr_chk = m_chk.group(2).strip()
            # Replace both with assignments + final return
            # Remove from m_ns.start() to m_chk.end() and replace with return
            # Keep any trailing code (like assertions/cleanup) AFTER m_chk? Check if cleanup is before println.
            tail_after = rest[m_chk.end():]
            # Strip std::process::exit(1) checks or keep them before returning
            repl = (
                f"let _u_ns: u64 = ({expr_ns}) as u64;\n"
                f'    let _u_chk: String = format!("{{}}", {expr_chk});\n'
            )
            # Replace exit(1) with panic! and insert return before final closing brace
            tail_after = re.sub(r"std::process::exit\([^)]*\);", 'panic!("bench check failed");', tail_after)
            last_brace = tail_after.rfind("}")
            tail_after = tail_after[:last_brace] + "    (_u_ns, _u_chk)\n" + tail_after[last_brace:]
            rest = rest[:m_ns.start()] + repl + tail_after

        # Handle early `std::process::exit(1)` if any before println
        rest = re.sub(r"std::process::exit\([^)]*\);", 'panic!("bench check failed");', rest)

        unit = out_dir / f"{mod_name}.rs"
        unit.write_text(f"#![allow(dead_code, unused_variables, unused_imports, unused_mut)]\n{prefix}pub fn run_bench() -> (u64, String){rest}", encoding="utf-8")
        mods.append(f"mod {mod_name};")
        calls.append(f'    {{ let (ns, chk) = {mod_name}::run_bench(); results.push(("{cat}/{name}", ns, chk)); }}')

    main_rs = out_dir / "main.rs"
    main_rs.write_text(
        "\n".join(mods)
        + "\n\nfn main() {\n"
        + f"    let mut results: Vec<(&str, u64, String)> = Vec::with_capacity({len(suites)});\n"
        + "\n".join(calls)
        + f'\n    println!("\\n{MARKER}");\n'
        + '    for (name, ns, chk) in results {\n'
        + '        println!("{} {} {}", name, ns, chk);\n'
        + "    }\n"
        + "}\n",
        encoding="utf-8",
    )
    return main_rs


# ---------------------------------------------------------------------------
# 3. Java unified single main class (reuses all 89 bench/java/*/*.java)
# ---------------------------------------------------------------------------

def generate_java_unified(suites: list[dict[str, object]], out_dir: Path) -> tuple[Path, list[Path]]:
    out_dir.mkdir(parents=True, exist_ok=True)
    java_sources: list[Path] = []
    calls: list[str] = []

    for idx, s in enumerate(suites):
        name = str(s["name"])
        cat = str(s["category"])
        jsrc = rb.java_source_path(s)
        assert jsrc is not None
        java_sources.append(jsrc)
        c_src = (BENCH_ROOT / str(s["c23"])).read_text(encoding="utf-8")
        signed = is_signed_c23(c_src)

        if name == "ConsolePrintBench":
            warmup = 0
        elif cat == "filesys" or cat == "time":
            warmup = 1
        elif cat == "concurrent":
            warmup = 2
        else:
            warmup = 5

        fmt_expr = "Long.toString(chk)" if signed else "Long.toUnsignedString(chk)"
        calls.append(
            f"        {{\n"
            f"            long sink = 0L;\n"
            f"            for (int w = 0; w < {warmup}; w++) {{ sink ^= {name}.run(); }}\n"
            f"            long t0 = System.nanoTime();\n"
            f"            long chk = {name}.run();\n"
            f"            long dt = System.nanoTime() - t0;\n"
            f"            if (sink == 0x123456789ABCDEFL && chk == 0L) {{ System.err.println(\"unreachable\"); }}\n"
            f"            names[{idx}] = \"{cat}/{name}\";\n"
            f"            times[{idx}] = dt;\n"
            f"            checks[{idx}] = {fmt_expr};\n"
            f"        }}"
        )

    n = len(suites)
    unified_java = out_dir / "UnifiedBench.java"
    unified_java.write_text(
        "public class UnifiedBench {\n"
        "    public static void main(String[] args) throws Exception {\n"
        f"        String[] names = new String[{n}];\n"
        f"        long[] times = new long[{n}];\n"
        f"        String[] checks = new String[{n}];\n"
        + "\n".join(calls)
        + f'\n        System.out.println("\\n{MARKER}");\n'
        + f"        for (int i = 0; i < {n}; i++) {{\n"
        + '            System.out.println(names[i] + " " + times[i] + " " + checks[i]);\n'
        + "        }\n"
        + "        System.out.flush();\n"
        + "    }\n"
        + "}\n",
        encoding="utf-8",
    )
    return unified_java, java_sources


# ---------------------------------------------------------------------------
# 4. Vex unified single binary
# ---------------------------------------------------------------------------

def generate_vex_unified(suites: list[dict[str, object]], out_dir: Path) -> Path:
    if out_dir.exists():
        shutil.rmtree(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    # Copy all helper .vex files (e.g. DispatchOp, OpAdd, ...) from bench/vex/<cat>/
    suite_paths = {BENCH_ROOT / str(s["path"]) for s in suites}
    for vf in (BENCH_ROOT / "vex").rglob("*.vex"):
        if vf not in suite_paths:
            rel = vf.relative_to(BENCH_ROOT / "vex")
            dst = out_dir / "vex" / "bench" / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(vf, dst)

    imports: list[str] = []
    calls: list[str] = []
    prints: list[str] = []

    for idx, s in enumerate(suites):
        name = str(s["name"])
        cat = str(s["category"])
        src_text = (BENCH_ROOT / str(s["path"])).read_text(encoding="utf-8")
        c_src = (BENCH_ROOT / str(s["c23"])).read_text(encoding="utf-8")
        signed = is_signed_c23(c_src)

        m_main = re.search(r"\bi32\s+main\s*\(\s*\)", src_text)
        if not m_main:
            raise RuntimeError(f"Vex {name}: could not find 'i32 main()'")

        prefix = src_text[:m_main.start()]
        rest = src_text[m_main.end():]

        # Ensure Console.println calls at end of main are replaced by _u_out[0]/_u_out[1]
        if name == "ConsolePrintBench":
            rest = re.sub(
                r'Console\.println\(""\);\s*Console\.println\(([^)]+)\);\s*Console\.println\(([^)]+)\);',
                r"_u_out[0] = (u64) (\1); _u_out[1] = (u64) (\2);",
                rest,
                count=1,
            )
        else:
            matches = list(re.finditer(r"Console\.println\(([^;]+)\);", rest))
            if len(matches) < 2:
                raise RuntimeError(f"Vex {name}: expected >=2 Console.println, found {len(matches)}")
            m_ns = matches[-2]
            m_chk = matches[-1]
            expr_ns = m_ns.group(1).strip()
            expr_chk = m_chk.group(1).strip()
            repl = f"_u_out[0] = (u64) ({expr_ns});\n        _u_out[1] = (u64) ({expr_chk});"
            rest = rest[:m_ns.start()] + repl + rest[m_chk.end():]

        # Insert bounds guard right after opening '{' of runBench
        brace_pos = rest.find("{")
        rest = rest[:brace_pos + 1] + "\n        if (_u_out.len < 2) return 1;\n" + rest[brace_pos + 1:]

        dest = out_dir / "vex" / "bench" / cat / f"{name}.vex"
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(f"{prefix}i32 runBench(array<u64> _u_out){rest}", encoding="utf-8")

        imports.append(f"#import vex.bench.{cat}.{name}")
        calls.append(
            f"        {name}.runBench(tmp);\n"
            f"        times[{idx}] = tmp[0];\n"
            f"        checks[{idx}] = tmp[1];"
        )
        if signed:
            prints.append(
                f'        Console.println("{cat}/{name}");\n'
                f"        Console.println(times[{idx}]);\n"
                f"        Console.println((i64) checks[{idx}]);"
            )
        else:
            prints.append(
                f'        Console.println("{cat}/{name}");\n'
                f"        Console.println(times[{idx}]);\n"
                f"        Console.println(checks[{idx}]);"
            )

    n = len(suites)
    main_vex = out_dir / "vex" / "bench" / "UnifiedBench.vex"
    main_vex.parent.mkdir(parents=True, exist_ok=True)
    main_vex.write_text(
        "/*\n"
        " * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception\n"
        " */\n\n"
        "#package vex.bench\n\n"
        "#import vex.lang.Console\n"
        + "\n".join(imports)
        + "\n\nclass UnifiedBench {\n"
        "    i32 main() {\n"
        f"        array<u64> times = Array({n});\n"
        f"        array<u64> checks = Array({n});\n"
        "        array<u64> tmp = Array(2);\n"
        + "\n".join(calls)
        + f'\n        Console.println("");\n'
        + f'        Console.println("{MARKER}");\n'
        + "\n".join(prints)
        + "\n        deconstruct(tmp);\n"
        + "        deconstruct(checks);\n"
        + "        deconstruct(times);\n"
        + "        return 0;\n"
        + "    }\n"
        + "}\n",
        encoding="utf-8",
    )
    return main_vex


# ---------------------------------------------------------------------------
# Build, run, parse, and report
# ---------------------------------------------------------------------------

def parse_unified_output(stdout: str) -> dict[str, tuple[int, str]]:
    idx = stdout.rfind(MARKER)
    if idx < 0:
        raise RuntimeError("Missing UNIFIED_RESULTS marker in stdout")
    lines = [raw.strip() for raw in stdout[idx + len(MARKER):].splitlines() if raw.strip()]
    out: dict[str, tuple[int, str]] = {}
    i = 0
    while i < len(lines):
        parts = lines[i].split()
        if len(parts) >= 3:
            out[parts[0]] = (int(parts[1]), parts[2])
            i += 1
        elif i + 2 < len(lines):
            out[lines[i]] = (int(lines[i + 1]), lines[i + 2])
            i += 3
        else:
            i += 1
    return out


def run_unified_binary(cmd: list[str], runs: int, warmup: int) -> tuple[dict[str, float], dict[str, str], float]:
    wrapped = rb.pcore_wrap_cmd(cmd)
    for _ in range(max(0, warmup)):
        r = subprocess.run(wrapped, capture_output=True, text=True, timeout=300)
        if r.returncode != 0:
            raise RuntimeError(f"Warmup failed ({r.returncode}): {(r.stderr or r.stdout)[-400:]}")

    samples: dict[str, list[int]] = {}
    checksums: dict[str, str] = {}
    wall_ms_list: list[float] = []

    for _ in range(max(1, runs)):
        t0 = time.perf_counter()
        r = subprocess.run(wrapped, capture_output=True, text=True, timeout=300)
        wall_ms_list.append((time.perf_counter() - t0) * 1000.0)
        if r.returncode != 0:
            raise RuntimeError(f"Run failed ({r.returncode}): {(r.stderr or r.stdout)[-400:]}")
        parsed = parse_unified_output(r.stdout)
        for k, (ns, chk) in parsed.items():
            samples.setdefault(k, []).append(ns)
            checksums[k] = chk

    med_ms = {k: round(statistics.median(v) / 1_000_000.0, 3) for k, v in samples.items()}
    return med_ms, checksums, round(statistics.median(wall_ms_list), 1)


def main() -> int:
    ap = argparse.ArgumentParser(description="Unified single-runner arena (1 binary per language, all 89 suites).")
    ap.add_argument("--runs", type=int, default=3, help="Timed full-suite runs per binary (default 3)")
    ap.add_argument("--warmup", type=int, default=1, help="Warmup runs per binary (default 1)")
    ap.add_argument("--save-json", default="", help="Save unified 4-way results JSON")
    ap.add_argument("--build-only", action="store_true", help="Only generate and compile the 4 unified binaries")
    args = ap.parse_args()

    suites = matched_suites()
    print(f"Generating unified single-runner harness for {len(suites)} suites -> {UNIFIED_DIR}")

    clang_bin = shutil.which("clang")
    rustc_bin = shutil.which("rustc") or "/opt/homebrew/bin/rustc"
    javac_bin = "/opt/homebrew/opt/openjdk/bin/javac" if Path("/opt/homebrew/opt/openjdk/bin/javac").exists() else shutil.which("javac")
    java_bin = "/opt/homebrew/opt/openjdk/bin/java" if Path("/opt/homebrew/opt/openjdk/bin/java").exists() else shutil.which("java")

    c23_dir = UNIFIED_DIR / "c23"
    rust_dir = UNIFIED_DIR / "rust"
    java_dir = UNIFIED_DIR / "java"
    vex_dir = UNIFIED_DIR / "vex"

    c23_srcs = generate_c23_unified(suites, c23_dir)
    rust_main = generate_rust_unified(suites, rust_dir)
    java_main, java_srcs = generate_java_unified(suites, java_dir)
    vex_main = generate_vex_unified(suites, vex_dir)

    # Compile 1 binary per language
    c23_bin = c23_dir / "unified_c23"
    rust_bin = rust_dir / "unified_rust"
    java_cls = java_dir / "classes"
    java_cls.mkdir(parents=True, exist_ok=True)
    vex_vexc = vex_dir / "unified_vex.vexc"
    vex_bin = vex_dir / "unified_vex"

    print("Compiling unified C23 binary...")
    t0 = time.perf_counter()
    r = subprocess.run([clang_bin, "-O2", "-std=c23", "-pthread", *(str(p) for p in c23_srcs), "-lm", "-o", str(c23_bin)], capture_output=True, text=True)
    if r.returncode != 0:
        print("C23 BUILD FAIL:\n" + r.stderr[:2000], file=sys.stderr)
        return 1
    print(f"  C23 OK ({(time.perf_counter() - t0):.2f}s) -> {c23_bin}")

    print("Compiling unified Rust binary...")
    t0 = time.perf_counter()
    r = subprocess.run([rustc_bin, "-O", str(rust_main), "-o", str(rust_bin)], capture_output=True, text=True)
    if r.returncode != 0:
        print("RUST BUILD FAIL:\n" + r.stderr[:2000], file=sys.stderr)
        return 1
    print(f"  Rust OK ({(time.perf_counter() - t0):.2f}s) -> {rust_bin}")

    print("Compiling unified Java class bundle...")
    t0 = time.perf_counter()
    r = subprocess.run([javac_bin, "-d", str(java_cls), *(str(p) for p in java_srcs), str(java_main)], capture_output=True, text=True)
    if r.returncode != 0:
        print("JAVA BUILD FAIL:\n" + r.stderr[:2000], file=sys.stderr)
        return 1
    print(f"  Java OK ({(time.perf_counter() - t0):.2f}s) -> {java_cls}")

    print("Compiling unified Vex native ARM64 binary...")
    t0 = time.perf_counter()
    r1 = subprocess.run([str(VEXC), "pack", str(vex_main), str(vex_vexc), "--stdlib", str(vex_dir), "--stdlib", str(WORKSPACE_ROOT / "library" / "core")], capture_output=True, text=True)
    if r1.returncode != 0:
        print("VEX PACK FAIL:\n" + (r1.stderr or r1.stdout)[:2000], file=sys.stderr)
        return 1
    r2 = subprocess.run([str(VEXC), "build", str(vex_vexc), str(vex_bin), "--unsigned"], capture_output=True, text=True)
    if r2.returncode != 0:
        print("VEX BUILD FAIL:\n" + (r2.stderr or r2.stdout)[:2000], file=sys.stderr)
        return 1
    print(f"  Vex OK ({(time.perf_counter() - t0):.2f}s) -> {vex_bin}")

    if args.build_only:
        return 0

    print(f"\nRunning unified binaries sequentially on macOS P-cores (warmup={args.warmup}, runs={args.runs})...")
    v_ms, v_chk, v_wall = run_unified_binary([str(vex_bin)], args.runs, args.warmup)
    print(f"  Vex  done: wall={v_wall}ms ({len(v_ms)} suites)")
    c_ms, c_chk, c_wall = run_unified_binary([str(c23_bin)], args.runs, args.warmup)
    print(f"  C23  done: wall={c_wall}ms ({len(c_ms)} suites)")
    r_ms, r_chk, r_wall = run_unified_binary([str(rust_bin)], args.runs, args.warmup)
    print(f"  Rust done: wall={r_wall}ms ({len(r_ms)} suites)")
    j_ms, j_chk, j_wall = run_unified_binary([java_bin, "-cp", str(java_cls), "UnifiedBench"], args.runs, args.warmup)
    print(f"  Java done: wall={j_wall}ms ({len(j_ms)} suites)")

    print(
        f"\nUnified single-runner arena ({platform.machine()}, {platform.system()}, median of {args.runs}, {len(suites)} suites)\n"
        f"{'Category':<11} {'Benchmark':<23} {'Vex ms':>8} {'C23 ms':>8} {'Rust ms':>8} {'Java ms':>8} "
        f"{'Vex/C23':>8} {'Vex/Rust':>9} {'Vex/Java':>9} {'Parity':>7}"
    )
    print("-" * 109)

    vc, vr, vj, jc = [], [], [], []
    passed = 0
    rows = []
    for s in suites:
        key = f"{s['category']}/{s['name']}"
        vk, ck, rk, jk = v_ms.get(key), c_ms.get(key), r_ms.get(key), j_ms.get(key)
        parity = (
            key in v_chk and key in c_chk and key in r_chk and key in j_chk
            and v_chk[key] == c_chk[key] == r_chk[key] == j_chk[key]
        )
        if parity:
            passed += 1
            if vk and ck: vc.append(vk / ck)
            if vk and rk: vr.append(vk / rk)
            if vk and jk: vj.append(vk / jk)
            if jk and ck: jc.append(jk / ck)
        pstr = "OK" if parity else "FAIL"
        print(
            f"{s['category']:<11} {s['name']:<23} {vk:8.3f} {ck:8.3f} {rk:8.3f} {jk:8.3f} "
            f"{rb.fmt_ratio(vk, ck):>8} {rb.fmt_ratio(vk, rk):>9} {rb.fmt_ratio(vk, jk):>9} {pstr:>7}"
        )
        if not parity:
            print(f"  MISMATCH {key}: vex={v_chk.get(key)} c23={c_chk.get(key)} rust={r_chk.get(key)} java={j_chk.get(key)}")
        rows.append({
            "category": s["category"],
            "name": s["name"],
            "vex_ms": vk, "c23_ms": ck, "rust_ms": rk, "java_ms": jk,
            "parity": parity,
            "checksums": {"vex": v_chk.get(key), "c23": c_chk.get(key), "rust": r_chk.get(key), "java": j_chk.get(key)},
        })

    print("-" * 109)
    gm = lambda xs: math.exp(sum(math.log(x) for x in xs) / len(xs)) if xs else 0.0
    print(
        f"Summary: {passed}/{len(suites)} parity OK | "
        f"geomean Vex/C23={gm(vc):.2f}x, Vex/Rust={gm(vr):.2f}x, Vex/Java={gm(vj):.2f}x, Java/C23={gm(jc):.2f}x"
    )
    print(f"Total single-process wall time: Vex={v_wall}ms, C23={c_wall}ms, Rust={r_wall}ms, Java={j_wall}ms")

    if args.save_json:
        Path(args.save_json).write_text(
            json.dumps({
                "host": {"timestamp_unix": int(time.time()), "arch": platform.machine(), "os": platform.platform(), "runs": args.runs, "warmup": args.warmup, "unified": True},
                "wall_ms": {"vex": v_wall, "c23": c_wall, "rust": r_wall, "java": j_wall},
                "suites": rows,
            }, indent=2),
            encoding="utf-8",
        )
        print(f"Saved: {args.save_json}")
    return 0 if passed == len(suites) else 1


if __name__ == "__main__":
    raise SystemExit(main())
