/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/buffer/MemcpyStrideBench.vex (1M strided copies).
 */

use std::time::Instant;

fn main() {
    let n: usize = 2_097_152;
    let mask: usize = n - 1;
    let mut src = vec![0u64; n];
    let mut dst = vec![0u64; n];
    for i in 0..n {
        src[i] = (i as u64).wrapping_mul(2654435761).wrapping_add(7);
    }

    let t0 = Instant::now();
    let mut idx: usize = 0;
    let mut acc: u64 = 0;
    for i in 0..1_000_000u32 {
        let v = src[idx];
        dst[idx] = v ^ (i as u64);
        acc = acc.wrapping_add(dst[idx]);
        idx = (idx + 17) & mask;
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}
