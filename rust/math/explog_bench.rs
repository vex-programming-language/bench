/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/ExpLogBench.vex (1,000,000 exp+log pairs).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for i in 0..1_000_000u32 {
        let x = ((i & 2047) as f64) * 0.0009765625;
        acc += x.exp() + (1.0 + x).ln();
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
