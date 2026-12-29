/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/AddBench.vex (1,000,000 ops).
 */

use std::hint::black_box;
use std::time::Instant;

#[inline(never)]
fn run_add_bench(count: u32) -> i64 {
    let mut isum: i64 = 0;
    let mut fsum: f64 = 0.0;
    for i in 0..count {
        isum += ((i.wrapping_mul(3).wrapping_add(1)) & 1023) as i64;
        fsum += 0.125;
    }
    isum + (fsum as i64)
}

fn main() {
    let count = black_box(1_000_000u32);
    let t0 = Instant::now();
    let check = run_add_bench(count);
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", check);
}
