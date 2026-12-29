/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/FmaBench.vex (1,000,000 FMA steps).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut s0: f64 = 1.0;
    let mut s1: f64 = 1.25;
    let mut s2: f64 = 1.5;
    let mut s3: f64 = 1.75;
    for i in 0..250_000u32 {
        let x = ((i & 1023) as f64) * 0.0009765625;
        s0 = s0 * 0.999999 + x * 0.5;
        s1 = s1 * 0.999998 + x * 0.75;
        s2 = s2 * 0.999997 + x * 0.25;
        s3 = s3 * 0.999996 + x * 0.125;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = ((s0 + s1 + s2 + s3) * 100.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
