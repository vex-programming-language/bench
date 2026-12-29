/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/StatsBench.vex (1,000,000 samples).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn run_stats_bench(count: u32) -> i64 {
    let mut mean: f64 = 0.0;
    let mut m2: f64 = 0.0;
    let mut min_val: f64 = 1_000_000.0;
    let mut max_val: f64 = -1_000_000.0;

    for i in 0..count {
        let x = (((i.wrapping_mul(17).wrapping_add(5)) & 1023) as f64) * 0.25;
        if x < min_val {
            min_val = x;
        }
        if x > max_val {
            max_val = x;
        }
        let delta = x - mean;
        mean = mean + delta / ((i + 1) as f64);
        let delta2 = x - mean;
        m2 = m2 + delta * delta2;
    }
    ((mean * 100.0) as i64)
        + ((m2 / 10_000.0) as i64)
        + ((min_val * 100.0) as i64)
        + ((max_val * 100.0) as i64)
}

fn main() {
    let count = black_box(1_000_000u32);
    let t0 = Instant::now();
    let check = run_stats_bench(count);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}
