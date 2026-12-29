/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/SqrtBench.vex (1,000,000 sqrt ops).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for i in 0..1_000_000u32 {
        let x = 1.0 + (((i.wrapping_mul(13).wrapping_add(7)) & 4095) as f64) * 0.25;
        acc += x.sqrt();
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
