/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Rust counterpart to bench/vex/buffer/UnalignedReadBench.vex (1M unaligned u64 loads).
 */

use std::time::Instant;

fn main() {
    let n: usize = 1_000_000;
    let total = n + 8;
    let mut buf = vec![0u8; total];
    for i in 0..total {
        buf[i] = ((i * 37 + 13) & 255) as u8;
    }

    let t0 = Instant::now();
    let mut acc: u64 = 0;
    for i in 0..n {
        let w = (buf[i] as u64)
            | ((buf[i + 1] as u64) << 8)
            | ((buf[i + 2] as u64) << 16)
            | ((buf[i + 3] as u64) << 24)
            | ((buf[i + 4] as u64) << 32)
            | ((buf[i + 5] as u64) << 40)
            | ((buf[i + 6] as u64) << 48)
            | ((buf[i + 7] as u64) << 56);
        acc ^= w.wrapping_add(i as u64);
    }
    let elapsed_ns = t0.elapsed().as_nanos() as u64;

    println!("{}", elapsed_ns);
    println!("{}", acc);
}
