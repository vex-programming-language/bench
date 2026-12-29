/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/FixedPointBench.vex (1,000,000 Q16.16 ops).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut y: i64 = 65536;
    let coeff: i64 = 62259;
    let mut acc: i64 = 0;
    for i in 0..1_000_000u32 {
        let sample = (((i.wrapping_mul(29).wrapping_add(11)) & 1023) as i64 - 512) * 128;
        y = ((y * coeff) >> 16) + ((sample * 3277) >> 16);
        if y > 1048576 {
            y = 1048576;
        }
        if y < -1048576 {
            y = -1048576;
        }
        acc = acc.wrapping_add(y);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}
