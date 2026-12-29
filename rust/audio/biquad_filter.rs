/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/audio/BiquadFilterBench.vex (1M samples).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let mut samples = vec![0.0f64; n];
    for i in 0..n {
        let v = (i & 31) as i32 - 16;
        samples[i] = (v as f64) * 0.0625;
    }

    let (b0, b1, b2, a1, a2) = (0.0625f64, 0.125f64, 0.0625f64, -0.5f64, 0.25f64);
    let t0 = Instant::now();
    let mut z1 = 0.0f64;
    let mut z2 = 0.0f64;
    let mut acc = 0.0f64;
    for i in 0..n {
        let x = samples[i];
        let y = b0 * x + z1;
        z1 = b1 * x - a1 * y + z2;
        z2 = b2 * x - a2 * y;
        acc += y * y;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    let check = (acc * 1024.0) as i64;
    println!("{}", elapsed_ns);
    println!("{}", check);
}
