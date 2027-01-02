#!/usr/bin/env python3
"""Head-to-head Vex embedded-.metallib vs Objective-C Metal GPU benchmark runner."""

from __future__ import annotations

import os
import statistics
import subprocess
import sys
import tempfile
from pathlib import Path


BENCH_ROOT = Path(__file__).resolve().parent.parent
WORKSPACE_ROOT = BENCH_ROOT.parent
VEXC = WORKSPACE_ROOT / "language" / "build" / "vexc"

METAL_SUITES = [
    {
        "name": "MetalComputeBench",
        "vex": BENCH_ROOT / "vex" / "gpu" / "MetalComputeBench.vex",
        "objc": BENCH_ROOT / "c23" / "gpu" / "metal_compute_bench.m",
        "work": "32 x 1M f32 FMA lighting lanes",
    },
    {
        "name": "MetalFragmentBench",
        "vex": BENCH_ROOT / "vex" / "gpu" / "MetalFragmentBench.vex",
        "objc": BENCH_ROOT / "c23" / "gpu" / "metal_fragment_bench.m",
        "work": "16 x 512x512 RGBA8 procedural fragment frames",
    },
]


def run_three(binary: Path, env_extra: dict[str, str]) -> tuple[float, str, str]:
    env = os.environ.copy()
    env.update(env_extra)
    times_ms: list[float] = []
    checksum = ""
    stderr_last = ""
    for _ in range(3):
        r = subprocess.run([str(binary)], capture_output=True, text=True, env=env)
        if r.returncode != 0:
            raise RuntimeError(f"{binary.name} failed rc={r.returncode}: {r.stderr}")
        lines = [ln.strip() for ln in r.stdout.strip().splitlines() if ln.strip()]
        if len(lines) < 2:
            raise RuntimeError(f"{binary.name} bad output: {r.stdout!r}")
        times_ms.append(int(lines[0]) / 1e6)
        checksum = lines[1]
        stderr_last = r.stderr.strip()
    return statistics.median(times_ms), checksum, stderr_last


def main() -> int:
    print("Vex (.metallib) vs Objective-C Metal GPU Benchmark Suite (arm64, Darwin, median of 3)")
    print(f"{'Benchmark':20s} {'MTLB':6s} {'Vex ms':>9s} {'ObjC ms':>9s} {'Vex/ObjC':>9s} {'Parity':>7s}  Notes")
    print("-" * 92)
    all_ok = True
    with tempfile.TemporaryDirectory(prefix="vex_metal_bench_") as tmp:
        tmp_dir = Path(tmp)
        for s in METAL_SUITES:
            vex_bin = tmp_dir / f"{s['name']}_vex"
            objc_bin = tmp_dir / f"{s['name']}_objc"
            rc_v = subprocess.run([str(VEXC), "build", "-o", str(vex_bin), str(s["vex"])],
                                  capture_output=True, text=True)
            if rc_v.returncode != 0:
                print(f"{s['name']:20s} FAIL   vexc build error: {rc_v.stderr[:200]}")
                all_ok = False
                continue
            rc_o = subprocess.run(
                ["clang", "-O2", "-fobjc-arc", "-framework", "Metal", "-framework", "Foundation",
                 "-o", str(objc_bin), str(s["objc"])],
                capture_output=True, text=True,
            )
            if rc_o.returncode != 0:
                print(f"{s['name']:20s} FAIL   clang build error: {rc_o.stderr[:200]}")
                all_ok = False
                continue

            vex_bytes = vex_bin.read_bytes()
            has_mtlb = b"MTLB" in vex_bytes
            vex_ms, vex_chk, vex_err = run_three(vex_bin, {"VEX_DISCRETE_TRACE": "1"})
            objc_ms, objc_chk, objc_err = run_three(objc_bin, {"METAL_BENCH_TRACE": "1"})
            parity = (vex_chk == objc_chk)
            if not parity:
                all_ok = False
            ratio = vex_ms / objc_ms if objc_ms > 0 else 0.0
            if "via MTLB-metallib" in vex_err:
                v_back = "Vex=Metal-GPU(MTLB)"
            elif "via MSL-source" in vex_err:
                v_back = "Vex=Metal-GPU(MSL)"
            else:
                v_back = "Vex=CPU-fallback"
            o_back = "ObjC=Metal-GPU" if "backend=Metal-GPU" in objc_err else "ObjC=CPU-fallback"
            mtlb_tag = "YES" if has_mtlb else "NO"
            print(f"{s['name']:20s} {mtlb_tag:6s} {vex_ms:9.3f} {objc_ms:9.3f} {ratio:8.2f}x {'OK' if parity else 'FAIL':>7s}  {v_back}, {o_back}")
            if not parity:
                print(f"  checksum mismatch: vex={vex_chk} objc={objc_chk}")
    return 0 if all_ok else 1


if __name__ == "__main__":
    sys.exit(main())
