/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust head-to-head counterpart to bench/time/TimeBench.vex.
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut prev = t0;
    let mut monotonic_count: u64 = 0;
    for _ in 0..1_000_000u32 {
        let cur = Instant::now();
        if cur >= prev {
            monotonic_count += 1;
        }
        prev = cur;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", monotonic_count);
    if monotonic_count != 1_000_000 {
        std::process::exit(1);
    }
}
