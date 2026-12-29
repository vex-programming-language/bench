/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/Atan2Bench.vex (1,000,000 atan2 ops).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for i in 0..1_000_000u32 {
        let y = ((i & 511) as f64) - 255.5;
        let x = (((i >> 9) & 511) as f64) - 255.5;
        acc += y.atan2(x);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 1000.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
