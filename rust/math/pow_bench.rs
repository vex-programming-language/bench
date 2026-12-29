/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/PowBench.vex (1,000,000 pow ops).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for i in 0..1_000_000u32 {
        let base = 1.01 + ((i & 255) as f64) * 0.01;
        let exp = 0.5 + (((i >> 8) & 255) as f64) * 0.0078125;
        acc += base.powf(exp);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
