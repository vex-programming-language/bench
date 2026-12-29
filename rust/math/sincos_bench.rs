/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/SinCosBench.vex (1,000,000 sin+cos pairs).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut acc: f64 = 0.0;
    for i in 0..1_000_000u32 {
        let x = ((i & 4095) as f64) * 0.0015339807878856412;
        acc += x.sin() + x.cos();
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 1000.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
