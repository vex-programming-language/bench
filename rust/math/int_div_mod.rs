/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/math/IntDivModBench.vex (1,000,000 u64 div+mod).
 */

use std::time::Instant;

fn main() {
    let t0 = Instant::now();
    let mut state: u64 = 88172645463325252;
    let mut acc: u64 = 0;
    for _ in 0..1_000_000u32 {
        state = state.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
        let divisor = ((state >> 32) & 65535) + 3;
        let q = state / divisor;
        let r = state % divisor;
        acc = acc.wrapping_add(q ^ r.wrapping_mul(31));
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}
